package top.hcode.hoj.controller.oj;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.vo.UserSubmissionAnalysisVO;
import top.hcode.hoj.service.oj.UserAnalysisService;

/**
 * 用户答题分析控制器
 */
@RestController
@RequestMapping("/api")
public class UserAnalysisController {

    @Autowired
    private UserAnalysisService userAnalysisService;

    /**
     * 获取用户答题数据分析
     * 未登录用户返回提示信息
     * 已登录用户返回完整的统计分析
     */
    @GetMapping("/user-submission-analysis")
    public CommonResult<UserSubmissionAnalysisVO> getUserSubmissionAnalysis() {
        return userAnalysisService.getUserSubmissionAnalysis();
    }
}
