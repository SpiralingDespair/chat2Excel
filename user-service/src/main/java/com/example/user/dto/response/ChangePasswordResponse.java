package com.example.user.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ChangePasswordResponse {

    private Long userId;

    private String username;

    private boolean success;
}
