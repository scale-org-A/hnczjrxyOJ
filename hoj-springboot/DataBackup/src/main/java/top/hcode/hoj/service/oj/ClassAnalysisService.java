package top.hcode.hoj.service.oj;

import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.vo.ClassAnalysisVO;

/**
 * 班级答题分析服务
 */
public interface ClassAnalysisService {

    /**
     * 获取管理员可管理的班级列表
     */
    CommonResult<ClassAnalysisVO> getManagedGroups();

    /**
     * 获取班级答题分析
     * @param gid 班级ID，不传则分析第一个管理的班级
     */
    CommonResult<ClassAnalysisVO> getClassAnalysis(Long gid);

    /**
     * 强制刷新班级答题分析（清除缓存重新计算）
     * @param gid 班级ID
     */
    CommonResult<ClassAnalysisVO> refreshClassAnalysis(Long gid);
}
