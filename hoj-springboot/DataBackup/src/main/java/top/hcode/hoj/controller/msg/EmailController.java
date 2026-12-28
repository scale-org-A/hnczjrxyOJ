package top.hcode.hoj.controller.msg;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import top.hcode.hoj.service.msg.EmailService;

import javax.annotation.Resource;

/**
 * @Author:xiaohai 2072158919@qq.com 海航源
 * @Date: 2025/6/1  下午6:37
 * @Version 1.0
 * @description
 */
@RestController
@RequestMapping("/api/admin/email")
public class EmailController {

    @Resource
    private EmailService emailService;

    @RequestMapping("/send")
    public void sendSimpleEmail(String to, String subject, String text) {
        emailService.sendSimpleEmail(to, subject, text);
    }

}
