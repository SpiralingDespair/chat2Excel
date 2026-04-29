package com.example.common.service;

/**
 * 邮件发送服务接口
 */
public interface EmailService {
    /**
     * 发送邮件验证码
     * @param to 收件人邮箱
     * @param code 验证码
     * @return 发送是否成功
     */
    boolean sendVerificationCode(String to,String code);

    //发送邮件到邮箱
    boolean sendEmailWithAttachment(String email,String subject,String content,String attachmentName,
                                    byte[] attachmentBytes,String attachmentType);
}
