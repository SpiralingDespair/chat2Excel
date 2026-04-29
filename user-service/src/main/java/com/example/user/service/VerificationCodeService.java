package com.example.user.service;

/**
 * 验证码服务相关接口
 */
public interface VerificationCodeService {

    /**
     * 发送验证码
     * @param email 邮箱
     * @return 过期时长
     */
    int sendCode(String email);

    /**
     * 校验验证码
     * @param email 邮箱
     * @param code 验证码
     * @return 是否校验通过
     */
    boolean verifyCode(String email, String code);

    /**
     * 通过验证码获取用户id
     * @param code 验证码
     * @return 是否有效
     */
    Long getUserId(String code);

    /**
     * 删除验证码
     * @param code 验证码
     */
    void remove(String code);
}
