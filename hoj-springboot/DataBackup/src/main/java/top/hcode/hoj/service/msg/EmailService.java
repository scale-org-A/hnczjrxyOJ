package top.hcode.hoj.service.msg;

/**
 * @Author:xiaohai 2072158919@qq.com 海航源
 * @Date: 2025/6/1  下午4:26
 * @Version 1.0
 * @description
 */
public interface EmailService {

    void sendSimpleEmail(String to, String subject, String text);

}
