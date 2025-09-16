package com.example.project.users.service;



import com.example.project.profile.changepassword.ChangePasswordRequest;
import com.example.project.users.dto.*;

public interface UserService {
    UserDto register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    UserDto me();
    UserDto changePassword(ChangePasswordRequest request);
}
