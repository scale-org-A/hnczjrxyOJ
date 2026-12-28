package top.hcode.hoj.pojo.vo;

import lombok.Data;

@Data
public class JudgeResultVO {
    private int status;
    private int time;
    private int memory;
    private String errorMessage;
}