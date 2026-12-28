package top.hcode.hoj.pojo.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * @Author:xiaohai 2072158919@qq.com 海航源
 * @Date: 2025/5/31  下午4:03
 * @Version 1.0
 * @description
 */
@Data
public class OJLoginDTO implements Serializable {

    @NotBlank(message = "学号/工号不能为空")
    private String number;

    @NotBlank(message = "密码不能为空")
    private String password;

    private Integer status;

}
