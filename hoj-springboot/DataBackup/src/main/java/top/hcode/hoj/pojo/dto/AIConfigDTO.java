package top.hcode.hoj.pojo.dto;

import lombok.*;
import lombok.experimental.Accessors;

/**
 * AI配置DTO
 */
@Data
@Accessors(chain = true)
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AIConfigDTO {

    /**
     * AI API 地址
     */
    private String apiUrl;

    /**
     * AI API Key
     */
    private String apiKey;

    /**
     * AI 模型名称
     */
    private String model;

    /**
     * 是否启用AI功能
     */
    private Boolean enabled;
}
