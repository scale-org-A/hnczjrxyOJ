package top.hcode.hoj.pojo.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;

@Data
public class WechatBindDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "ticket不能为空")
    private String ticket;

    @NotBlank(message = "学号不能为空")
    private String number;

    @NotBlank(message = "密码不能为空")
    private String password;
}
