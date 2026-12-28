package top.hcode.hoj.pojo.vo;

import lombok.Data;
import top.hcode.hoj.pojo.dto.UserSubmissionAnalysisDTO;

/**
 * 用户答题分析结果 VO（返回给前端）
 */
@Data
public class UserSubmissionAnalysisVO {

    // 是否已登录
    private Boolean isLoggedIn;

    // 统计数据
    private UserSubmissionAnalysisDTO statistics;

    // AI分析结果（Markdown格式）
    private String aiAnalysis;

    // 分析生成时间
    private Long analysisTime;
}