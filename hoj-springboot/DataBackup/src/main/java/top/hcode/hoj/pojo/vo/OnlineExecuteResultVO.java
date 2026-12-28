package top.hcode.hoj.pojo.vo;

import lombok.Builder;
import lombok.Data;
import top.hcode.hoj.utils.Constants;

/**
 * 在线执行结果视图对象
 */
@Data
@Builder
public class OnlineExecuteResultVO {
    // 执行状态 (使用现有判题状态常量)
    private Integer status;
    
    // 原始输入数据
    private String input;
    
    // 程序标准输出
    private String output;
    
    // 程序错误输出
    private String error;
    
    // 时间消耗(ms)
    private Long time;
    
    // 内存消耗(KB)
    private Long memory;


}
