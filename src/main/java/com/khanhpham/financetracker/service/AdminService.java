package com.khanhpham.financetracker.service;

import com.khanhpham.financetracker.dto.response.UserResponse;
import java.util.List;

public interface AdminService {
    List<UserResponse> getAllUsers();
    void disableUser(long id);
    void enableUser(long id);
    void deleteUser(long id);
    void restoreUser(long id);
}
