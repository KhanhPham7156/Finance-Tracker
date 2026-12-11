package com.khanhpham.financetracker.service.impl;

import com.khanhpham.financetracker.config.CacheConfig;
import com.khanhpham.financetracker.dto.request.ChangePasswordRequest;
import com.khanhpham.financetracker.dto.request.UserUpdateRequest;
import com.khanhpham.financetracker.dto.response.UserResponse;
import com.khanhpham.financetracker.model.Users;
import com.khanhpham.financetracker.repository.UsersRepository;
import com.khanhpham.financetracker.service.UserService;
import com.khanhpham.financetracker.util.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserServiceImpl implements UserService {

    private final UsersRepository usersRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public UserServiceImpl(UsersRepository usersRepository, PasswordEncoder passwordEncoder) {
        this.usersRepository = usersRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String username) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));
        return UserMapper.mapToUserResponse(user);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.USER_DETAILS_CACHE, allEntries = true)
    public UserResponse updateCurrentUser(String username, UserUpdateRequest userUpdateRequest) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));
        if (userUpdateRequest.getFullName() != null) {
            user.setFullName(userUpdateRequest.getFullName());
        }
        if (userUpdateRequest.getPhoneNumber() != null) {
            user.setPhoneNumber(userUpdateRequest.getPhoneNumber());
        }
        if (userUpdateRequest.getAvatarUrl() != null) {
            user.setAvatarUrl(userUpdateRequest.getAvatarUrl());
        }
        if (userUpdateRequest.getDefaultCurrency() != null) {
            user.setDefaultCurrency(userUpdateRequest.getDefaultCurrency());
        }
        if (userUpdateRequest.getLanguage() != null) {
            user.setLanguage(userUpdateRequest.getLanguage());
        }
        if (userUpdateRequest.getTimezone() != null) {
            user.setTimezone(userUpdateRequest.getTimezone());
        }
        user = usersRepository.save(user);
        return UserMapper.mapToUserResponse(user);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.USER_DETAILS_CACHE, allEntries = true)
    public UserResponse changePassword(String username, ChangePasswordRequest changePasswordRequest) {
        Users user = usersRepository.findByUsernameAndDeletedAtIsNull(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        if (!passwordEncoder.matches(changePasswordRequest.getCurrentPassword(), user.getPassword())) {
            throw new BadCredentialsException("Current password is incorrect");
        }

        if (!changePasswordRequest.getNewPassword().equals(changePasswordRequest.getConfirmPassword())) {
            throw new IllegalArgumentException("New password and confirm password do not match");
        }

        user.setPassword(passwordEncoder.encode(changePasswordRequest.getNewPassword()));
        user = usersRepository.save(user);

        return UserMapper.mapToUserResponse(user);
    }
}
