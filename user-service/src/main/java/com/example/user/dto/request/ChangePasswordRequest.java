package com.example.user.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ChangePasswordRequest {
    @NotBlank(message = "当前密码必填")
    private String currentPassword;
    @NotBlank(message = "新密码不能为空")
    @Size(min = 6,max = 64,message = "新密码长度介于6到64之间")
    private String newPassword;
    @NotBlank(message = "确认密码不能为空")
    private String confirmPassword;
}
