package top.hcode.hoj.controller;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import top.hcode.hoj.common.CommonResult;
import top.hcode.hoj.common.ResultStatus;
import top.hcode.hoj.common.exception.SystemError;
import top.hcode.hoj.dao.JudgeServerEntityService;
import top.hcode.hoj.pojo.dto.*;
import top.hcode.hoj.pojo.entity.judge.Judge;
import top.hcode.hoj.service.JudgeService;

import java.util.HashMap;
import java.util.Objects;


/**
 * @Author: Himit_ZH
 * @Date: 2020/10/29 22:22
 * @Description: 处理代码提交
 */
/**
 * 处理代码提交的控制器类，提供判题、测试、编译等相关功能接口
 */
@RestController
@RefreshScope
public class JudgeController {

    @Autowired
    private JudgeService judgeService;

    // 判题服务凭证，用于接口调用鉴权
    @Value("${hoj.judge.token:no_judge_token}")
    private String judgeToken;

    @Value("${hoj-judge-server.remote-judge.open}")
    private Boolean openRemoteJudge;

    @Autowired
    private JudgeServerEntityService judgeServerEntityService;

    /**
     * 获取判题服务器版本信息
     * @return CommonResult<HashMap<String, Object>> 包含服务器信息的响应结果
     */
    @RequestMapping("/version")
    public CommonResult<HashMap<String, Object>> getVersion() {
        return CommonResult.successResponse(judgeServerEntityService.getJudgeServerInfo(), "运行正常");
    }

    /**
     * 处理题目判题请求
     * @param toJudgeDTO 判题请求数据传输对象，包含判题凭证和判题信息
     * @return 通用响应结果，包含操作状态信息
     * @note 需要进行双重校验：1.凭证校验 2.判题参数完整性校验
     */
    @PostMapping(value = "/judge")
    public CommonResult<Void> submitProblemJudge(@RequestBody ToJudgeDTO toJudgeDTO) {

        // 判题凭证校验
        if (!Objects.equals(toJudgeDTO.getToken(), judgeToken)) {
            return CommonResult.errorResponse("对不起！您使用的判题服务调用凭证不正确！访问受限！", ResultStatus.ACCESS_DENIED);
        }

        // 判题参数完整性校验
        Judge judge = toJudgeDTO.getJudge();

        if (judge == null || judge.getSubmitId() == null || judge.getUid() == null || judge.getPid() == null) {
            return CommonResult.errorResponse("调用参数错误！请检查您的调用参数！");
        }

        judgeService.judge(judge);

        return CommonResult.successResponse("判题机评测完成！");
    }


    /**
     * 处理测试判题请求（用于题目自测）
     * @param testJudgeReq 测试判题请求对象，包含代码、语言、资源限制等参数
     * @return 包含测试判题结果的通用响应
     * @note 需要校验6个必要参数和调用凭证
     */
    @PostMapping(value = "/test-judge")
    public CommonResult<TestJudgeRes> submitProblemTestJudge(@RequestBody TestJudgeReq testJudgeReq) {

        // 测试判题参数完整性校验
        if (testJudgeReq == null
                || StringUtils.isEmpty(testJudgeReq.getCode())
                || StringUtils.isEmpty(testJudgeReq.getLanguage())
                || StringUtils.isEmpty(testJudgeReq.getUniqueKey())
                || testJudgeReq.getTimeLimit() == null
                || testJudgeReq.getMemoryLimit() == null
                || testJudgeReq.getStackLimit() == null) {
            return CommonResult.errorResponse("调用参数错误！请检查您的调用参数！");
        }

        // 调用凭证校验
        if (!Objects.equals(testJudgeReq.getToken(), judgeToken)) {
            return CommonResult.errorResponse("对不起！您使用的判题服务调用凭证不正确！访问受限！", ResultStatus.ACCESS_DENIED);
        }
        return CommonResult.successResponse(judgeService.testJudge(testJudgeReq));
    }

    /**
     * 编译特殊评判程序（SPJ）
     * @param compileDTO 编译请求对象，包含代码、题目ID、语言等信息
     * @return 包含编译结果的通用响应
     * @throws SystemError 编译过程中可能抛出的系统错误
     */
    @PostMapping(value = "/compile-spj")
    public CommonResult<Void> compileSpj(@RequestBody CompileDTO compileDTO) {

        if (!Objects.equals(compileDTO.getToken(), judgeToken)) {
            return CommonResult.errorResponse("对不起！您使用的判题服务调用凭证不正确！访问受限！", ResultStatus.ACCESS_DENIED);
        }

        try {
            judgeService.compileSpj(compileDTO.getCode(), compileDTO.getPid(), compileDTO.getLanguage(), compileDTO.getExtraFiles());
            return CommonResult.successResponse(null, "编译成功！");
        } catch (SystemError systemError) {
            return CommonResult.errorResponse(systemError.getStderr(), ResultStatus.SYSTEM_ERROR);
        }
    }

    /**
     * 编译交互程序
     * @param compileDTO 编译请求对象，包含代码、题目ID、语言等信息
     * @return 包含编译结果的通用响应
     * @throws SystemError 编译过程中可能抛出的系统错误
     */
    @PostMapping(value = "/compile-interactive")
    public CommonResult<Void> compileInteractive(@RequestBody CompileDTO compileDTO) {

        if (!Objects.equals(compileDTO.getToken(), judgeToken)) {
            return CommonResult.errorResponse("对不起！您使用的判题服务调用凭证不正确！访问受限！", ResultStatus.ACCESS_DENIED);
        }

        try {
            judgeService.compileInteractive(compileDTO.getCode(), compileDTO.getPid(), compileDTO.getLanguage(), compileDTO.getExtraFiles());
            return CommonResult.successResponse(null, "编译成功！");
        } catch (SystemError systemError) {
            return CommonResult.errorResponse(systemError.getStderr(), ResultStatus.SYSTEM_ERROR);
        }
    }

    /**
     * 处理远程判题请求
     * @param toJudgeDTO 判题请求数据传输对象
     * @return 通用响应结果
     * @note 需要先检查远程判题功能是否开启
     */
    @PostMapping(value = "/remote-judge")
    public CommonResult<Void> remoteJudge(@RequestBody ToJudgeDTO toJudgeDTO) {
        // 远程判题功能开关检查
        if (!openRemoteJudge) {
            return CommonResult.errorResponse("对不起！该判题服务器未开启远程虚拟判题功能！", ResultStatus.ACCESS_DENIED);
        }

        // 凭证校验
        if (!Objects.equals(toJudgeDTO.getToken(), judgeToken)) {
            return CommonResult.errorResponse("对不起！您使用的判题服务调用凭证不正确！访问受限！", ResultStatus.ACCESS_DENIED);
        }

        // 判题参数校验
        if (toJudgeDTO.getJudge() == null) {
            return CommonResult.errorResponse("请求参数不能为空！");
        }

        judgeService.remoteJudge(toJudgeDTO);

        return CommonResult.successResponse("提交成功");
    }



}