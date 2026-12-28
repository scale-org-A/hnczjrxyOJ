package top.hcode.hoj.controller.oj;

import org.apache.shiro.SecurityUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import top.hcode.hoj.annotation.AnonApi;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.common.result.ResultStatus;
import top.hcode.hoj.manager.oj.WechatOauthManager;
import top.hcode.hoj.pojo.dto.WechatBindDTO;
import top.hcode.hoj.pojo.vo.WechatOauthFinalizeVO;
import top.hcode.hoj.shiro.AccountProfile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/oauth/wechat")
public class WechatOauthController {

    @Resource
    private WechatOauthManager wechatOauthManager;

    /**
     * 跳转微信扫码授权页
     */
    @GetMapping("/login")
    @AnonApi
    public void login(@RequestParam(value = "redirect", required = false) String redirect,
                      HttpServletResponse response) throws StatusFailException, IOException {
        wechatOauthManager.redirectToWechatAuthorize(redirect, response);
    }

    /**
     * 微信授权回调
     */
    @GetMapping("/callback")
    @AnonApi
    public void callback(@RequestParam("code") String code,
                         @RequestParam("state") String state,
                         HttpServletResponse response) throws StatusFailException, IOException {
        wechatOauthManager.handleWechatCallback(code, state, response);
    }

    /**
     * 前端回调页调用，判断是否已绑定并在已绑定时直接完成登录
     */
    @GetMapping("/finalize")
    @AnonApi
    public CommonResult<WechatOauthFinalizeVO> finalizeLogin(@RequestParam("ticket") String ticket,
                                                             HttpServletResponse response,
                                                             HttpServletRequest request) throws StatusFailException {
        return CommonResult.successResponse(wechatOauthManager.finalizeLogin(ticket, response, request));
    }

    /**
     * 首次微信登录绑定学号账号
     */
    @PostMapping("/bind")
    @AnonApi
    public CommonResult<WechatOauthFinalizeVO> bind(@Validated @RequestBody WechatBindDTO bindDTO,
                                                    HttpServletResponse response,
                                                    HttpServletRequest request) throws StatusFailException {
        return CommonResult.successResponse(wechatOauthManager.bindAndLogin(bindDTO, response, request));
    }

    @GetMapping("/bind-status")
    public CommonResult<Map<String, Object>> getWechatBindStatus() throws StatusFailException {
        AccountProfile accountProfile = (AccountProfile) SecurityUtils.getSubject().getPrincipal();
        if (accountProfile == null) {
            return CommonResult.errorResponse("Please login first", ResultStatus.ACCESS_DENIED);
        }
        boolean bound = wechatOauthManager.getWechatBindStatus(accountProfile.getUid());
        Map<String, Object> result = new HashMap<>();
        result.put("bound", bound);
        return CommonResult.successResponse(result);
    }

    @PostMapping("/unbind")
    public CommonResult<Void> unbindWechatAccount() throws StatusFailException {
        AccountProfile accountProfile = (AccountProfile) SecurityUtils.getSubject().getPrincipal();
        if (accountProfile == null) {
            return CommonResult.errorResponse("Please login first", ResultStatus.ACCESS_DENIED);
        }
        wechatOauthManager.unbindWechatAccount(accountProfile.getUid());
        return CommonResult.successResponse();
    }
}
