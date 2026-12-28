package top.hcode.hoj;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;

@SpringBootTest
@Slf4j
@Disabled("Manual email integration test.")
public class EmailConfigTest {

    @Autowired
    private JavaMailSender mailSender;

    @Value("${hoj.email.username}")
    private String emailUsername;

    // 设置默认的管理员邮箱
    @Value("${admin.email.username}")
    private String ADMIN_EMAIL;

    @Test
    public void testSendEmail() throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true);
        helper.setFrom(emailUsername);
        helper.setTo(ADMIN_EMAIL);
        helper.setSubject("测试邮件02");
        helper.setText("这是一封测试邮件02");
        mailSender.send(message);
        log.info("邮件发送成功!,helper:{}",helper);
    }
}
