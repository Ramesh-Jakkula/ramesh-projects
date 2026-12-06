package com.social.userservice.service;

import com.social.userservice.dto.request.LoginRequest;
import com.social.userservice.dto.request.RefreshTokenRequest;
import com.social.userservice.dto.request.RegisterRequest;
import com.social.userservice.dto.response.AuthResponse;
import com.social.userservice.dto.response.UserResponse;

public interface AuthService {

    UserResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(RefreshTokenRequest request);

    void logout(String refreshToken);
}
