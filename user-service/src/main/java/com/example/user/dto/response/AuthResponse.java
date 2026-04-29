package com.example.user.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AuthResponse {
    private Long userId;

    private String userName;

    private String email;

    private String token;

    private String tokenExpireTime;

    private Boolean isNewUser;
}
