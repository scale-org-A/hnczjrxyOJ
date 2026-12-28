package top.hcode.hoj.pojo.dto;

import lombok.Data;

@Data
public class OnlineExecuteDTO {

    // 用户代码
    private String code;
    
    // 编程语言
    private String language;
    
    // 用户自定义输入
    private String userInput;
    
    // 时间限制（可选）
    private Integer timeLimit;
    
    // 内存限制（可选）
    private Integer memoryLimit;
}
