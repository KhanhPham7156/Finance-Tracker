package com.khanhpham.financetracker.security;

import com.khanhpham.financetracker.exception.UsernameNotFoundException;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.repository.UsersRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * Resolves the authenticated user's lightweight metadata or JPA proxy from {@link SecurityContextHolder}
 * so service methods avoid redundant {@code SELECT} queries against {@code users}.
 * Falls back to {@link UsersRepository} when no matching {@link UserDetailsImpl} principal is present
 * (such as in unit tests or non-HTTP invocations).
 */
public final class SecurityUserContext {

    private SecurityUserContext() {
    }

    public static Optional<UserDetailsImpl> getAuthenticatedUser(String username) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof UserDetailsImpl details) {
            if (username != null && username.equals(details.getUsername())) {
                return Optional.of(details);
            }
        }
        return Optional.empty();
    }

    public static Users resolveActiveUser(String username, UsersRepository usersRepository) {
        return getAuthenticatedUser(username)
                .map(details -> Users.builder()
                        .id(details.getId())
                        .username(details.getUsername())
                        .email(details.getEmail())
                        .defaultCurrency(details.getDefaultCurrency())
                        .isActive(details.isActive())
                        .build())
                .orElseGet(() -> usersRepository.findByUsernameAndDeletedAtIsNull(username)
                        .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username)));
    }

    public static Users resolveUserReference(String username, Users resolvedUser, UsersRepository usersRepository) {
        return getAuthenticatedUser(username).isPresent()
                ? usersRepository.getReferenceById(resolvedUser.getId())
                : resolvedUser;
    }
}
