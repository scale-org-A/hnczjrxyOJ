package top.hcode.hoj.pojo.dto;

import lombok.Data;
import java.util.List;

/**
 * AI 编程助手请求 DTO
 * 支持多轮对话
 */
@Data
public class AIRequestDTO {

    // 功能类型
    private String functionType;

    // 当前用户输入
    private String content;

    // 编程语言（可选）
    private String language;

    // 历史对话记录（用于多轮对话）
    private List<MessageDTO> history;

    @Data
    public static class MessageDTO {
        private String role;  // user 或 assistant
        private String content;
    }
}