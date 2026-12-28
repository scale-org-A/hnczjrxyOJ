package top.hcode.hoj.pojo.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * 用户答题统计数据 DTO
 */
@Data
public class UserSubmissionAnalysisDTO {

    // 用户ID
    private String uid;

    // 用户名
    private String username;

    // 总提交数
    private Integer totalSubmissions;

    // AC提交数
    private Integer acSubmissions;

    // AC率（百分比）
    private Double acRate;

    // 各状态统计 Map<状态名, 数量>
    private Map<String, Integer> statusDistribution;

    // 编程语言使用分布 Map<语言, 数量>
    private Map<String, Integer> languageDistribution;

    // 题目难度分布 Map<难度, AC数量>
    private Map<Integer, Integer> difficultyDistribution;

    // 已解决题目数
    private Integer solvedCount;

    // 最近7天提交趋势
    private List<DailySubmissionVO> recentSubmissions;

    // 最近错题列表
    private List<WrongProblemVO> recentWrongProblems;

    // 尝试但未AC的题目数
    private Integer attemptedButNotSolved;

    @Data
    public static class DailySubmissionVO {
        private String date;
        private Integer total;
        private Integer ac;
    }

    @Data
    public static class WrongProblemVO {
        private Long pid;
        private String displayId;
        private String title;
        private Integer wrongCount;
        private String lastErrorType;
        private Integer difficulty;
    }
}
