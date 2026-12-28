package top.hcode.hoj.controller.oj;

import org.apache.shiro.authz.annotation.RequiresAuthentication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.vo.ClassAnalysisVO;
import top.hcode.hoj.service.oj.ClassAnalysisService;

/**
 * 班级答题分析控制器
 * 管理员/教师查看班级学生答题情况
 */
@RestController
@RequestMapping("/api")
public class ClassAnalysisController {

    @Autowired
    private ClassAnalysisService classAnalysisService;

    /**
     * 获取管理员可管理的班级列表
     */
    @RequiresAuthentication
    @GetMapping("/managed-groups")
    public CommonResult<ClassAnalysisVO> getManagedGroups() {
        return classAnalysisService.getManagedGroups();
    }

    /**
     * 获取班级答题分析
     * @param gid 班级ID，不传则分析第一个管理的班级
     */
    @RequiresAuthentication
    @GetMapping("/class-analysis")
    public CommonResult<ClassAnalysisVO> getClassAnalysis(@RequestParam(required = false) Long gid) {
        return classAnalysisService.getClassAnalysis(gid);
    }

    /**
     * 强制刷新班级答题分析（清除缓存重新计算）
     * @param gid 班级ID
     */
    @RequiresAuthentication
    @PostMapping("/class-analysis/refresh")
    public CommonResult<ClassAnalysisVO> refreshClassAnalysis(@RequestParam Long gid) {
        return classAnalysisService.refreshClassAnalysis(gid);
    }
}
