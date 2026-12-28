package top.hcode.hoj.service.msg.impl;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.service.msg.EmailService;

import javax.annotation.Resource;
import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;

/**
 * @Author:xiaohai 2072158919@qq.com 海航源
 * @Date: 2025/6/1  下午4:27
 * @Version 1.0
 * @description
 */
@Service
@Slf4j
public class EmailServiceImpl implements EmailService{

    @Resource
    private JavaMailSender mailSender;

    @Value("${hoj.email.username}")
    private String emailUsername;

    /**
     * 发送简单文本邮件
     * @param to 收件人邮箱
     * @param subject 邮件主题
     * @param text 邮件内容
     */
    @Override
    public void sendSimpleEmail(String to, String subject, String text) {
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            // 使用配置的邮箱地址
            helper.setFrom(emailUsername);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(text);
            mailSender.send(message);
            log.info("邮件发送成功,请管理员注意查收");
        } catch (MessagingException e) {
            log.error("邮件发送失败", e);
        }
    }
}
