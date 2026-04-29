package com.example.user.service;

import com.example.user.dto.request.AuthRequest;
import com.example.user.dto.request.ChangePasswordRequest;
import com.example.user.dto.response.AuthResponse;
import com.example.user.dto.response.ChangePasswordResponse;
import com.example.user.dto.response.UserInfoResponse;

/**
 * 用户服务相关接口
 */
public interface UserService {
    AuthResponse auth(AuthRequest authRequest);

    UserInfoResponse getUserInfo(String authorization);

    ChangePasswordResponse changePassword(ChangePasswordRequest changePasswordRequest, String token);

    void logout(String authorization);
}
