package com.example.user.dto.request;

import lombok.Data;

@Data
public class AuthRequest {

    private String username;

    private String password;

    private String email;

    private String verificationCode;
}
