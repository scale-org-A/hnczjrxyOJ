package top.hcode.hoj.pojo.vo;

import lombok.Data;
import top.hcode.hoj.pojo.dto.ClassAnalysisDTO;

/**
 * 班级答题分析结果 VO（返回给前端）
 */
@Data
public class ClassAnalysisVO {

    // 是否有权限查看
    private Boolean hasPermission;

    // 提示信息（无权限时显示）
    private String message;

    // 班级列表（管理员管理的班级）
    private java.util.List<GroupInfo> groups;

    // 当前分析的班级ID
    private Long currentGid;

    // 统计数据
    private ClassAnalysisDTO statistics;

    // AI分析结果（Markdown格式）
    private String aiAnalysis;

    // 分析生成时间
    private Long analysisTime;

    @Data
    public static class GroupInfo {
        private Long id;
        private String name;
        private Integer memberCount;
    }
}
