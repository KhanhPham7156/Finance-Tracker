package com.khanhpham.financetracker.security;

import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.UserRole;
import com.khanhpham.financetracker.repository.UsersRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SecurityUserContextTest {

    @Mock
    private UsersRepository usersRepository;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void resolveActiveUser_whenMatchingPrincipalInSecurityContext_skipsDatabaseLookup() {
        Users user = Users.builder()
                .id(42L)
                .username("alice")
                .email("alice@example.com")
                .password("encoded")
                .defaultCurrency("USD")
                .role(UserRole.USER)
                .isActive(true)
                .build();
        UserDetailsImpl principal = UserDetailsImpl.build(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );

        Users resolved = SecurityUserContext.resolveActiveUser("alice", usersRepository);

        assertThat(resolved.getId()).isEqualTo(42L);
        assertThat(resolved.getUsername()).isEqualTo("alice");
        assertThat(resolved.getDefaultCurrency()).isEqualTo("USD");
        verifyNoInteractions(usersRepository);
    }

    @Test
    void resolveUserReference_whenAuthenticated_usesGetReferenceByIdWithoutSelect() {
        Users user = Users.builder()
                .id(42L)
                .username("alice")
                .email("alice@example.com")
                .password("encoded")
                .defaultCurrency("VND")
                .role(UserRole.USER)
                .isActive(true)
                .build();
        UserDetailsImpl principal = UserDetailsImpl.build(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );
        Users proxyRef = Users.builder().id(42L).build();
        when(usersRepository.getReferenceById(42L)).thenReturn(proxyRef);

        Users resolved = SecurityUserContext.resolveActiveUser("alice", usersRepository);
        Users ref = SecurityUserContext.resolveUserReference("alice", resolved, usersRepository);

        assertThat(ref).isSameAs(proxyRef);
        verify(usersRepository).getReferenceById(42L);
        verifyNoMoreInteractions(usersRepository);
    }

    @Test
    void resolveActiveUser_whenSecurityContextEmpty_fallsBackToRepository() {
        Users dbUser = Users.builder()
                .id(7L)
                .username("bob")
                .defaultCurrency("VND")
                .build();
        when(usersRepository.findByUsernameAndDeletedAtIsNull("bob")).thenReturn(Optional.of(dbUser));

        Users resolved = SecurityUserContext.resolveActiveUser("bob", usersRepository);

        assertThat(resolved).isSameAs(dbUser);
        verify(usersRepository).findByUsernameAndDeletedAtIsNull("bob");
    }

    @Test
    void resolveActiveUser_whenSecurityContextEmptyAndUserMissing_throwsUsernameNotFound() {
        when(usersRepository.findByUsernameAndDeletedAtIsNull("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> SecurityUserContext.resolveActiveUser("ghost", usersRepository))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
