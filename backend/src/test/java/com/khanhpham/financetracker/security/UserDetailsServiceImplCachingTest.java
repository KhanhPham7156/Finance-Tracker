package com.khanhpham.financetracker.security;

import com.khanhpham.financetracker.config.CacheConfig;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.model.enums.UserRole;
import com.khanhpham.financetracker.repository.UsersRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {CacheConfig.class, UserDetailsServiceImpl.class})
class UserDetailsServiceImplCachingTest {

    @Autowired
    private UserDetailsServiceImpl userDetailsService;

    @Autowired
    private CacheManager cacheManager;

    @MockitoBean
    private UsersRepository usersRepository;

    @BeforeEach
    void clearCache() {
        Cache cache = cacheManager.getCache(CacheConfig.USER_DETAILS_CACHE);
        if (cache != null) {
            cache.clear();
        }
    }

    @Test
    void loadUserByUsername_cachesSubsequentLookupsAndRefetchesAfterEviction() {
        Users user = Users.builder()
                .id(10L)
                .username("alice")
                .email("alice@example.com")
                .password("encoded")
                .defaultCurrency("USD")
                .role(UserRole.USER)
                .isActive(true)
                .build();
        when(usersRepository.findByUsernameAndDeletedAtIsNull("alice")).thenReturn(Optional.of(user));

        UserDetails first = userDetailsService.loadUserByUsername("alice");
        UserDetails second = userDetailsService.loadUserByUsername("alice");

        assertThat(first).isInstanceOf(UserDetailsImpl.class);
        assertThat(((UserDetailsImpl) second).getId()).isEqualTo(10L);
        assertThat(((UserDetailsImpl) second).getDefaultCurrency()).isEqualTo("USD");
        verify(usersRepository, times(1)).findByUsernameAndDeletedAtIsNull("alice");

        Cache cache = cacheManager.getCache(CacheConfig.USER_DETAILS_CACHE);
        assertThat(cache).isNotNull();
        cache.clear();

        userDetailsService.loadUserByUsername("alice");
        verify(usersRepository, times(2)).findByUsernameAndDeletedAtIsNull("alice");
    }
}
