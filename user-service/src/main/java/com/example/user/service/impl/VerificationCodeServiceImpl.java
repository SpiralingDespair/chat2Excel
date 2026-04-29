package com.example.user.service.impl;

import com.example.common.service.EmailService;
import com.example.common.service.RedisService;
import com.example.user.entity.UserEntity;
import com.example.user.mapper.UserMapper;
import com.example.user.service.VerificationCodeService;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class VerificationCodeServiceImpl implements VerificationCodeService {

    @Autowired
    private EmailService emailService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private RedisService redisService;

    @Override
    public int sendCode(String email) {
        //1,生成验证码
        String code = String.valueOf((int)(Math.random()*900000)+100000);

        //2.发送验证码
        boolean ifSendSuccess = emailService.sendVerificationCode(email, code);

        //3.查询数据库的判断逻辑 (根据邮箱去查询users表,存在即为登录，不存在即为注册)
        UserEntity user = userMapper.findByLoginKey(email);

        //新注册
        if(user == null) {
            user = new UserEntity();
            user.setId(0L);
            user.setUserName(email);
        }
        //验证码信息写到redis缓存
        redisService.storeVerificationCode(code, user.getId(), user.getUserName());

        if(ifSendSuccess){
            log.info("[验证码发送成功],验证码{} 已经发送至{}",code,email);
            return 300;
        }else{
            log.error("[验证码发送失败],验证码{} 没有发送至{}",code,email);
            return -1;
        }
    }

    @Override
    public boolean verifyCode(String email, String code) {
        return redisService.isCodeValid(code);
    }

    @Override
    public Long getUserId(String code) {
        return redisService.getUserIdByCode(code);
    }

    @Override
    public void remove(String code) {
        redisService.remove(code);
    }
}
