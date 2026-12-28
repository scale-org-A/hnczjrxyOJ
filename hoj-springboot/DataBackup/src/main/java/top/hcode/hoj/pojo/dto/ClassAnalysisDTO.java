package top.hcode.hoj.pojo.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * 班级答题统计数据 DTO
 */
@Data
public class ClassAnalysisDTO {

    // 班级ID
    private Long gid;

    // 班级名称
    private String groupName;

    // 班级成员数
    private Integer memberCount;

    // === 整体统计 ===

    // 总提交数
    private Integer totalSubmissions;

    // AC提交数
    private Integer acSubmissions;

    // 整体AC率
    private Double acRate;

    // 已解决题目总数（去重）
    private Integer totalSolvedProblems;

    // === 错误类型分布 ===
    private Map<String, Integer> statusDistribution;

    // === 语言使用分布 ===
    private Map<String, Integer> languageDistribution;

    // === 题目难度分布（已解决） ===
    private Map<Integer, Integer> difficultyDistribution;

    // === 题目标签分析（薄弱知识点） ===
    private List<TagStatVO> weakTags;

    // === 最近7天提交趋势 ===
    private List<DailySubmissionVO> recentSubmissions;

    // === 学生个人统计 ===
    private List<StudentStatVO> studentStats;

    // === 高频错题 ===
    private List<WrongProblemVO> frequentWrongProblems;

    // === 难题排行（AC率最低的题目） ===
    private List<HardProblemVO> hardProblems;

    @Data
    public static class DailySubmissionVO {
        private String date;
        private Integer total;
        private Integer ac;
    }

    @Data
    public static class StudentStatVO {
        private String uid;
        private String username;
        private String realname;
        private Integer totalSubmissions;
        private Integer acSubmissions;
        private Double acRate;
        private Integer solvedCount;
    }

    @Data
    public static class TagStatVO {
        private String tagName;
        private Integer totalAttempts;  // 总尝试次数
        private Integer acCount;        // AC次数
        private Double acRate;          // AC率
        private Integer studentCount;   // 尝试该标签的学生数
    }

    @Data
    public static class WrongProblemVO {
        private Long pid;
        private String displayId;
        private String title;
        private Integer wrongCount;     // 错误提交总数
        private Integer studentCount;   // 错误学生数
        private String mainErrorType;   // 主要错误类型
        private Integer difficulty;
    }

    @Data
    public static class HardProblemVO {
        private Long pid;
        private String displayId;
        private String title;
        private Integer difficulty;
        private Integer attemptCount;   // 尝试人数
        private Integer acCount;        // AC人数
        private Double acRate;          // AC率
    }
}
