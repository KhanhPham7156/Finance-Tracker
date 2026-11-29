package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.dto.response.AccountResponse;
import com.khanhpham.financetracker.dto.response.UserResponse;
import com.khanhpham.financetracker.exception.AccountNotFoundException;
import com.khanhpham.financetracker.model.Accounts;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.AccountType;
import com.khanhpham.financetracker.model.enums.UserRole;
import com.khanhpham.financetracker.repository.AccountsRepository;
import com.khanhpham.financetracker.repository.RefreshTokensRepository;
import com.khanhpham.financetracker.repository.UsersRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminServiceImplTest {

    @Mock
    private UsersRepository usersRepository;

    @Mock
    private RefreshTokensRepository refreshTokensRepository;

    @Mock
    private AccountsRepository accountsRepository;

    @InjectMocks
    private AdminServiceImpl adminService;

    private Users activeUser;
    private Accounts account;

    @BeforeEach
    void setUp() {
        activeUser = Users.builder()
                .id(1L)
                .username("alice")
                .email("alice@example.com")
                .role(UserRole.USER)
                .isActive(true)
                .build();

        account = Accounts.builder()
                .id(10L)
                .user(activeUser)
                .name("Main Wallet")
                .type(AccountType.CASH)
                .currencyCode("VND")
                .initialBalance(new BigDecimal("1000.00"))
                .currentBalance(new BigDecimal("1000.00"))
                .isActive(true)
                .build();
    }

    // ==================== getAllUsers ====================

    @Test
    void getAllUsers_returnsAllNonDeletedUsers() {
        when(usersRepository.findByDeletedAtIsNull()).thenReturn(List.of(activeUser));

        List<UserResponse> result = adminService.getAllUsers();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(0).getUsername()).isEqualTo("alice");
    }

    // ==================== disableUser ====================

    @Test
    void disableUser_whenExists_deactivatesUserAndRevokesTokens() {
        when(usersRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(activeUser));

        adminService.disableUser(1L);

        assertThat(activeUser.getIsActive()).isFalse();
        verify(usersRepository).save(activeUser);
        verify(refreshTokensRepository).deleteByUserId(1L);
    }

    @Test
    void disableUser_whenNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByIdAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminService.disableUser(99L))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("99");

        verify(usersRepository, never()).save(any());
        verifyNoInteractions(refreshTokensRepository);
    }

    // ==================== enableUser ====================

    @Test
    void enableUser_whenExists_activatesUser() {
        activeUser.setIsActive(false);
        when(usersRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(activeUser));

        adminService.enableUser(1L);

        assertThat(activeUser.getIsActive()).isTrue();
        verify(usersRepository).save(activeUser);
    }

    @Test
    void enableUser_whenNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByIdAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminService.enableUser(99L))
                .isInstanceOf(UsernameNotFoundException.class);
        verify(usersRepository, never()).save(any());
    }

    // ==================== deleteUser ====================

    @Test
    void deleteUser_whenExists_softDeletesDeactivatesAndRevokesTokens() {
        when(usersRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(activeUser));

        adminService.deleteUser(1L);

        assertThat(activeUser.getDeletedAt()).isNotNull();
        assertThat(activeUser.getIsActive()).isFalse();
        verify(usersRepository).save(activeUser);
        verify(refreshTokensRepository).deleteByUserId(1L);
    }

    @Test
    void deleteUser_whenNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findByIdAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminService.deleteUser(99L))
                .isInstanceOf(UsernameNotFoundException.class);
        verifyNoInteractions(refreshTokensRepository);
    }

    // ==================== restoreUser ====================

    @Test
    void restoreUser_whenExists_clearsDeletedAtAndActivates() {
        activeUser.setDeletedAt(LocalDateTime.now().minusDays(1));
        activeUser.setIsActive(false);
        when(usersRepository.findById(1L)).thenReturn(Optional.of(activeUser));

        adminService.restoreUser(1L);

        assertThat(activeUser.getDeletedAt()).isNull();
        assertThat(activeUser.getIsActive()).isTrue();
        verify(usersRepository).save(activeUser);
    }

    @Test
    void restoreUser_whenNotFound_throwsUsernameNotFoundException() {
        when(usersRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminService.restoreUser(99L))
                .isInstanceOf(UsernameNotFoundException.class);
        verify(usersRepository, never()).save(any());
    }

    // ==================== restoreAccount ====================

    @Test
    void restoreAccount_whenExists_clearsDeletedAtAndActivates() {
        account.setDeletedAt(LocalDateTime.now().minusDays(1));
        account.setIsActive(false);
        when(accountsRepository.findById(10L)).thenReturn(Optional.of(account));

        adminService.restoreAccount(10L);

        assertThat(account.getDeletedAt()).isNull();
        assertThat(account.getIsActive()).isTrue();
        verify(accountsRepository).save(account);
    }

    @Test
    void restoreAccount_whenNotFound_throwsAccountNotFoundException() {
        when(accountsRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminService.restoreAccount(999L))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessage("Account not found with id: 999");
        verify(accountsRepository, never()).save(any());
    }

    // ==================== getAllAccounts ====================

    @Test
    void getAllAccounts_withoutUserIdExcludeDeleted_callsFindByDeletedAtIsNull() {
        when(accountsRepository.findByDeletedAtIsNull()).thenReturn(List.of(account));

        List<AccountResponse> result = adminService.getAllAccounts(null, false);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(10L);
        verify(accountsRepository).findByDeletedAtIsNull();
    }

    @Test
    void getAllAccounts_withoutUserIdIncludeDeleted_callsFindAll() {
        when(accountsRepository.findAll()).thenReturn(List.of(account));

        List<AccountResponse> result = adminService.getAllAccounts(null, true);

        assertThat(result).hasSize(1);
        verify(accountsRepository).findAll();
    }

    @Test
    void getAllAccounts_withUserIdExcludeDeleted_callsFindByUserIdAndDeletedAtIsNull() {
        when(usersRepository.existsById(1L)).thenReturn(true);
        when(accountsRepository.findByUserIdAndDeletedAtIsNull(1L)).thenReturn(List.of(account));

        List<AccountResponse> result = adminService.getAllAccounts(1L, false);

        assertThat(result).hasSize(1);
        verify(accountsRepository).findByUserIdAndDeletedAtIsNull(1L);
    }

    @Test
    void getAllAccounts_withUserIdIncludeDeleted_callsFindByUserId() {
        when(usersRepository.existsById(1L)).thenReturn(true);
        when(accountsRepository.findByUserId(1L)).thenReturn(List.of(account));

        List<AccountResponse> result = adminService.getAllAccounts(1L, true);

        assertThat(result).hasSize(1);
        verify(accountsRepository).findByUserId(1L);
    }

    @Test
    void getAllAccounts_withNonExistentUserId_throwsUsernameNotFoundException() {
        when(usersRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> adminService.getAllAccounts(99L, false))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("99");
        verifyNoInteractions(accountsRepository);
    }
}
