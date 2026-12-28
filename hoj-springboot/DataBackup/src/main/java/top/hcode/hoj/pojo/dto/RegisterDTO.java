package top.hcode.hoj.pojo.dto;

import lombok.Data;
import lombok.experimental.Accessors;
import org.springframework.lang.Nullable;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * @Author: Haihangyuan
 * @Date: 2025/11/12/10:32
 * @Description: 注册数据实体类
 */
@Data
@Accessors(chain = true)
public class RegisterDTO implements Serializable {

    @Nullable
    private String uuid;

    @NotBlank(message = "学号不能为空")
    private String number;

    @NotBlank(message = "用户名不能为空")
    private String username;

    @NotBlank(message = "真实姓名不能为空")
    private String realname;

    @NotBlank(message = "密码不能为空")
    private String password;

    @NotBlank(message = "默认为未激活用户")
    private String status = "1";

    @Nullable
    private String nickname;

}