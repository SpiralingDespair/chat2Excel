package com.example.common.service;

public interface RedisService {

    /**
     * 根据验证码写缓存
     * @param code 验证码
     * @param userId 用户ID
     * @param userName 用户名
     */
    void storeVerificationCode(String code,Long userId,String userName);

    /**
     * 根据验证码获取用户ID信息
     * @param code 验证码
     * @return ID
     */
    Long getUserIdByCode(String code);

    /**
     * 校验验证码是否有效
     * @param code 验证码
     * @return 是否有效
     */
    boolean isCodeValid(String code);

    /**
     * 删除验证码
     * @param code 验证码
     */
    void remove(String code);

    /**
     * 把生成好的token存储到redis
     * @param token token
     * @param userId id
     * @param username 姓名
     * @param expireSeconds 过期时间
     */
    void storeToken(String token,Long userId,String username,long expireSeconds);

    /**
     * 用于处理重复登陆
     * @param userId id
     * @param token token
     * @param expireSeconds 过期时间
     */
    void storeUserActiveToken(Long userId,String token,long expireSeconds);

    /**
     * 获取用户token
     * @param userId id
     * @return token
     */
    String getUserToken(Long userId);

    /**
     * 判断用户是否登录
     * @param userId 用户ID
     * @return 是否登录
     */
    boolean isUserLogged(Long userId);

    Long getUserIdByAuthorization(String authorization);

    void removeAuthorization(String authorization);

}
