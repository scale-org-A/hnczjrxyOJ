package top.hcode.hoj.service.oj;

import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.vo.UserSubmissionAnalysisVO;

/**
 * 用户答题分析服务接口
 */
public interface UserAnalysisService {

    /**
     * 获取用户答题数据分析
     * @return 分析结果
     */
    CommonResult<UserSubmissionAnalysisVO> getUserSubmissionAnalysis();
}
