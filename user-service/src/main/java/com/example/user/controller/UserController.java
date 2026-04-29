package com.example.user.controller;

import com.example.common.annotation.LogOperation;
import com.example.common.util.Result;
import com.example.user.dto.request.AuthRequest;
import com.example.user.dto.request.ChangePasswordRequest;
import com.example.user.dto.request.SendCodeRequest;
import com.example.user.dto.response.AuthResponse;
import com.example.user.dto.response.ChangePasswordResponse;
import com.example.user.dto.response.SendCodeResponse;
import com.example.user.dto.response.UserInfoResponse;
import com.example.user.service.UserService;
import com.example.user.service.VerificationCodeService;
import jakarta.validation.Valid;
import lombok.extern.java.Log;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 用户服务控制器
 */
@RestController
@RequestMapping("/users")
public class UserController {

    @Autowired
    private VerificationCodeService verificationCodeService;

    @Autowired
    private UserService userService;
    /**
     * 发送邮箱验证码
     */
    @PostMapping("/verification-code")
    @LogOperation("发送验证码")
    public Result<SendCodeResponse> sendVerificationCode(@RequestBody @Valid SendCodeRequest sendCodeRequest){
        int expireSeconds = verificationCodeService.sendCode(sendCodeRequest.getEmail());
        String sendTo = maskEmail(sendCodeRequest.getEmail());
        SendCodeResponse sendCodeResponse= SendCodeResponse.builder()
                .expireTime(expireSeconds)
                .sendTo(sendTo).build();
        return Result.success("验证码发送成功",sendCodeResponse);
    }

    @PostMapping("/auth")
    @LogOperation("统一认证注册与登录")
    public Result<AuthResponse> auth(@RequestBody @Valid AuthRequest authRequest){
        AuthResponse authResponse = userService.auth(authRequest);
        String message = authResponse.getIsNewUser() ? "注册并登陆成功" : "登陆成功";
        return Result.success(message,authResponse);
    }

    /**
     * 用户消息查询
     * @param authorization 令牌
     * @return 用户消息
     */
    @GetMapping("/info")
    @LogOperation("用户信息查询")
    public Result<UserInfoResponse> getUserInfo(@RequestHeader(value = "Authorization",required = true) String authorization){
        return Result.success("success",userService.getUserInfo(authorization));
    }

    @PostMapping("/change-password")
    @LogOperation("修改密码")
    public Result<ChangePasswordResponse> changePassword(
            @RequestHeader(value = "Authorization",required = true) String authorization,
            @RequestBody @Valid ChangePasswordRequest changePasswordRequest
    ){
        return Result.success("success",userService.changePassword(changePasswordRequest, authorization));
    }


    /**
     * 用户退出系统
     */
    @PostMapping("/logout")
    @LogOperation("用户退出")
    public Result<String> logout(@RequestHeader(value = "Authorization",required = true) String authorization){
        userService.logout(authorization);
        return Result.success("登出成功",null);
    }
    /**
     * 邮箱脱敏
     * @param email 邮箱
     * @return 脱敏后邮箱
     */
    private String maskEmail(String email) {
        String [] parts = email.split("@",2);
        String name=parts[0];
        String domain=parts[1];
        if(name.length()<=2){
            return name.charAt(0)+"***@"+domain;
        }
        return name.substring(0,2)+"***@"+domain;
    }
}
