package com.example.user.dto.response;

import lombok.Builder;
import lombok.Data;

/**
 * 用户信息
 */
@Data
@Builder
public class UserInfoResponse {
    private Long userId;

    private String username;

    private String email;
}
