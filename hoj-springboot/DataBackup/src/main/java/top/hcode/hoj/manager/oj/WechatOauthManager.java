package top.hcode.hoj.manager.oj;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.shiro.SecurityUtils;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.config.WechatOauthConfig;
import top.hcode.hoj.dao.user.UserRoleEntityService;
import top.hcode.hoj.dao.user.UserWechatAuthEntityService;
import top.hcode.hoj.pojo.bo.WechatOauthStateBO;
import top.hcode.hoj.pojo.bo.WechatOauthTicketBO;
import top.hcode.hoj.pojo.dto.WechatBindDTO;
import top.hcode.hoj.pojo.entity.user.UserWechatAuth;
import top.hcode.hoj.pojo.vo.UserInfoVO;
import top.hcode.hoj.pojo.vo.UserRolesVO;
import top.hcode.hoj.pojo.vo.WechatOauthFinalizeVO;
import top.hcode.hoj.shiro.AccountProfile;
import top.hcode.hoj.utils.Constants;
import top.hcode.hoj.utils.RedisUtils;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Component
@Slf4j(topic = "hoj")
public class WechatOauthManager {

    private static final long STATE_EXPIRE_SECONDS = 300;
    private static final long TICKET_EXPIRE_SECONDS = 600;

    private static final String STATUS_BOUND = "BOUND";
    private static final String STATUS_NEED_BIND = "NEED_BIND";

    private static final String WECHAT_AUTHORIZE_URL = "https://open.weixin.qq.com/connect/qrconnect";
    private static final String WECHAT_ACCESS_TOKEN_URL = "https://api.weixin.qq.com/sns/oauth2/access_token";
    private static final String WECHAT_USERINFO_URL = "https://api.weixin.qq.com/sns/userinfo";

    @Resource
    private WechatOauthConfig wechatOauthConfig;

    @Resource
    private RedisUtils redisUtils;

    @Resource
    private UserWechatAuthEntityService userWechatAuthEntityService;

    @Resource
    private UserRoleEntityService userRoleEntityService;

    @Resource
    private PassportManager passportManager;

    public void redirectToWechatAuthorize(String redirect, HttpServletResponse response) throws StatusFailException, IOException {
        checkWechatConfig();
        String state = IdUtil.fastSimpleUUID();

        WechatOauthStateBO stateBO = new WechatOauthStateBO();
        stateBO.setRedirect(sanitizeRedirect(redirect));
        redisUtils.set(buildStateCacheKey(state), stateBO, STATE_EXPIRE_SECONDS);

        String wechatCallback = encode(wechatOauthConfig.getCallbackUrl());
        String authorizeUrl = WECHAT_AUTHORIZE_URL
                + "?appid=" + encode(wechatOauthConfig.getAppId())
                + "&redirect_uri=" + wechatCallback
                + "&response_type=code"
                + "&scope=snsapi_login"
                + "&state=" + encode(state)
                + "#wechat_redirect";
        response.sendRedirect(authorizeUrl);
    }

    public void handleWechatCallback(String code, String state, HttpServletResponse response) throws StatusFailException, IOException {
        checkWechatConfig();
        if (StrUtil.isBlank(code) || StrUtil.isBlank(state)) {
            throw new StatusFailException("微信授权参数缺失，请重试！");
        }

        WechatOauthStateBO stateBO = getState(state);
        if (stateBO == null) {
            throw new StatusFailException("微信授权状态已失效，请重新登录！");
        }
        redisUtils.del(buildStateCacheKey(state));

        JSONObject tokenJson = requestWechatAccessToken(code);
        String accessToken = tokenJson.getStr("access_token");
        String openid = tokenJson.getStr("openid");
        String unionid = tokenJson.getStr("unionid");

        if (StrUtil.isBlank(accessToken) || StrUtil.isBlank(openid)) {
            throw new StatusFailException("微信授权失败，请稍后重试！");
        }

        if (StrUtil.isBlank(unionid)) {
            unionid = requestWechatUnionId(accessToken, openid);
        }

        WechatOauthTicketBO ticketBO = new WechatOauthTicketBO();
        ticketBO.setOpenid(openid);
        ticketBO.setUnionid(unionid);
        ticketBO.setRedirect(stateBO.getRedirect());

        String ticket = IdUtil.fastSimpleUUID();
        redisUtils.set(buildTicketCacheKey(ticket), ticketBO, TICKET_EXPIRE_SECONDS);

        String frontendCallbackUrl = appendQueryParam(wechatOauthConfig.getFrontendCallbackUrl(), "ticket", ticket);
        frontendCallbackUrl = appendQueryParam(frontendCallbackUrl, "redirect", stateBO.getRedirect());
        response.sendRedirect(frontendCallbackUrl);
    }

    public WechatOauthFinalizeVO finalizeLogin(String ticket,
                                               HttpServletResponse response,
                                               HttpServletRequest request) throws StatusFailException {
        checkWechatConfig();
        WechatOauthTicketBO ticketBO = getTicket(ticket);
        if (ticketBO == null) {
            throw new StatusFailException("微信登录票据已失效，请重新扫码登录！");
        }

        UserWechatAuth bindInfo = getBindInfo(ticketBO);
        if (bindInfo == null) {
            WechatOauthFinalizeVO result = new WechatOauthFinalizeVO();
            result.setStatus(STATUS_NEED_BIND);
            result.setTicket(ticket);
            result.setRedirect(ticketBO.getRedirect());
            return result;
        }

        Long uid = parseUid(bindInfo.getUid());
        UserInfoVO userInfo = passportManager.loginByUid(uid, response, request);
        redisUtils.del(buildTicketCacheKey(ticket));

        WechatOauthFinalizeVO result = new WechatOauthFinalizeVO();
        result.setStatus(STATUS_BOUND);
        result.setUserInfo(userInfo);
        result.setRedirect(ticketBO.getRedirect());
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public WechatOauthFinalizeVO bindAndLogin(WechatBindDTO bindDTO,
                                              HttpServletResponse response,
                                              HttpServletRequest request) throws StatusFailException {
        checkWechatConfig();
        WechatOauthTicketBO ticketBO = getTicket(bindDTO.getTicket());
        if (ticketBO == null) {
            throw new StatusFailException("微信登录票据已失效，请重新扫码登录！");
        }

        UserRolesVO userRolesVO = verifyUserCredentials(bindDTO.getNumber(), bindDTO.getPassword());

        UserWechatAuth currentBindInfo = getBindInfo(ticketBO);
        if (currentBindInfo != null && !StrUtil.equals(currentBindInfo.getUid(), userRolesVO.getUid())) {
            throw new StatusFailException("该微信账号已绑定其他学号，请更换微信后重试！");
        }

        QueryWrapper<UserWechatAuth> uidQuery = new QueryWrapper<>();
        uidQuery.eq("uid", userRolesVO.getUid())
                .eq("app_env", getCurrentAppEnv());
        UserWechatAuth uidBindInfo = userWechatAuthEntityService.getOne(uidQuery, false);
        if (uidBindInfo != null && !isSameWechat(uidBindInfo, ticketBO)) {
            throw new StatusFailException("该学号在当前环境已绑定其他微信账号，请先解绑后再试！");
        }

        if (currentBindInfo == null) {
            UserWechatAuth bindEntity = new UserWechatAuth();
            bindEntity.setUid(userRolesVO.getUid());
            bindEntity.setWechatUnionid(StrUtil.isNotBlank(ticketBO.getUnionid()) ? ticketBO.getUnionid() : null);
            bindEntity.setWechatOpenid(ticketBO.getOpenid());
            bindEntity.setAppEnv(getCurrentAppEnv());
            boolean saveOk = userWechatAuthEntityService.save(bindEntity);
            if (!saveOk) {
                throw new StatusFailException("账号绑定失败，请稍后重试！");
            }
        }

        Long uid = parseUid(userRolesVO.getUid());
        UserInfoVO userInfo = passportManager.loginByUid(uid, response, request);
        redisUtils.del(buildTicketCacheKey(bindDTO.getTicket()));

        WechatOauthFinalizeVO result = new WechatOauthFinalizeVO();
        result.setStatus(STATUS_BOUND);
        result.setUserInfo(userInfo);
        result.setRedirect(ticketBO.getRedirect());
        return result;
    }

    private UserRolesVO verifyUserCredentials(String number, String password) throws StatusFailException {
        String trimNumber = number == null ? "" : number.trim();
        String trimPassword = password == null ? "" : password.trim();

        if (StringUtils.isEmpty(trimNumber) || StringUtils.isEmpty(trimPassword)) {
            throw new StatusFailException("学号或密码不能为空！");
        }
        if (trimNumber.length() > 20) {
            throw new StatusFailException("学号长度应该为1~20位！");
        }
        if (trimPassword.length() < 6 || trimPassword.length() > 20) {
            throw new StatusFailException("密码长度应该为6~20位！");
        }

        UserRolesVO userRolesVO = userRoleEntityService.oJgetUserRoles(null, trimNumber);
        if (userRolesVO == null) {
            throw new StatusFailException("用户名、学号或密码错误！请注意大小写！");
        }
        if (userRolesVO.getStatus() == 1) {
            throw new StatusFailException("账号正在审核中，请等待管理员处理");
        }
        if (!StrUtil.equals(userRolesVO.getPassword(), SecureUtil.md5(trimPassword))) {
            throw new StatusFailException("用户名、学号或密码错误！请注意大小写！");
        }
        if (userRolesVO.getStatus() != 0) {
            throw new StatusFailException("该账户未激活，请联系管理员进行处理！");
        }
        return userRolesVO;
    }

    private UserWechatAuth getBindInfo(WechatOauthTicketBO ticketBO) {
        QueryWrapper<UserWechatAuth> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("app_env", getCurrentAppEnv());
        if (StrUtil.isNotBlank(ticketBO.getUnionid())) {
            queryWrapper.eq("wechat_unionid", ticketBO.getUnionid());
        } else {
            queryWrapper.eq("wechat_openid", ticketBO.getOpenid());
        }
        return userWechatAuthEntityService.getOne(queryWrapper, false);
    }

    private JSONObject requestWechatAccessToken(String code) throws StatusFailException {
        Map<String, Object> params = new HashMap<>();
        params.put("appid", wechatOauthConfig.getAppId());
        params.put("secret", wechatOauthConfig.getAppSecret());
        params.put("code", code);
        params.put("grant_type", "authorization_code");

        String resp = HttpUtil.get(WECHAT_ACCESS_TOKEN_URL, params);
        JSONObject result = JSONUtil.parseObj(resp);
        checkWechatResp(result);
        return result;
    }

    private String requestWechatUnionId(String accessToken, String openid) {
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("access_token", accessToken);
            params.put("openid", openid);
            params.put("lang", "zh_CN");
            String resp = HttpUtil.get(WECHAT_USERINFO_URL, params);
            JSONObject result = JSONUtil.parseObj(resp);
            if (result.containsKey("errcode")) {
                log.warn("request wechat unionid failed, resp:{}", resp);
                return null;
            }
            return result.getStr("unionid");
        } catch (Exception e) {
            log.warn("request wechat unionid exception, msg:{}", e.getMessage());
            return null;
        }
    }

    private void checkWechatResp(JSONObject result) throws StatusFailException {
        if (result == null) {
            throw new StatusFailException("微信授权失败，请稍后重试！");
        }
        if (result.containsKey("errcode")) {
            Integer errCode = result.getInt("errcode");
            String errMsg = result.getStr("errmsg");
            throw new StatusFailException("微信授权失败(" + errCode + "): " + errMsg);
        }
    }

    private WechatOauthStateBO getState(String state) {
        Object cache = redisUtils.get(buildStateCacheKey(state));
        if (cache instanceof WechatOauthStateBO) {
            return (WechatOauthStateBO) cache;
        }
        return null;
    }

    private WechatOauthTicketBO getTicket(String ticket) {
        if (StrUtil.isBlank(ticket)) {
            return null;
        }
        Object cache = redisUtils.get(buildTicketCacheKey(ticket));
        if (cache instanceof WechatOauthTicketBO) {
            WechatOauthTicketBO ticketBO = (WechatOauthTicketBO) cache;
            if (StrUtil.isNotBlank(ticketBO.getOpenid())) {
                return ticketBO;
            }
        }
        return null;
    }

    private boolean isSameWechat(UserWechatAuth bindInfo, WechatOauthTicketBO ticketBO) {
        if (StrUtil.isNotBlank(ticketBO.getUnionid()) && StrUtil.isNotBlank(bindInfo.getWechatUnionid())) {
            return StrUtil.equals(bindInfo.getWechatUnionid(), ticketBO.getUnionid());
        }
        return StrUtil.equals(bindInfo.getWechatOpenid(), ticketBO.getOpenid());
    }

    private String sanitizeRedirect(String redirect) {
        if (StrUtil.isBlank(redirect)) {
            return "/home";
        }
        String clean = redirect.trim();
        if (!clean.startsWith("/")) {
            return "/home";
        }
        return clean;
    }

    private Long parseUid(String uid) throws StatusFailException {
        try {
            return Long.parseLong(uid);
        } catch (Exception e) {
            throw new StatusFailException("账号数据异常，无法完成登录！");
        }
    }

    private void checkWechatConfig() throws StatusFailException {
        if (!Boolean.TRUE.equals(wechatOauthConfig.getEnabled())
                || StrUtil.hasBlank(wechatOauthConfig.getAppId(),
                wechatOauthConfig.getAppSecret(),
                wechatOauthConfig.getCallbackUrl(),
                wechatOauthConfig.getFrontendCallbackUrl())) {
            throw new StatusFailException("微信登录未配置，请联系管理员！");
        }
    }

    private String getCurrentAppEnv() {
        return StrUtil.blankToDefault(wechatOauthConfig.getAppEnv(), "dev");
    }

    private String buildStateCacheKey(String state) {
        return Constants.Account.WECHAT_OAUTH_STATE.getCode() + state;
    }

    private String buildTicketCacheKey(String ticket) {
        return Constants.Account.WECHAT_OAUTH_TICKET.getCode() + ticket;
    }

    private String encode(String value) {
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return "";
        }
    }

    private String appendQueryParam(String url, String key, String value) {
        String separator = url.contains("?") ? "&" : "?";
        return url + separator + key + "=" + encode(StrUtil.blankToDefault(value, ""));
    }

    public boolean getWechatBindStatus(String uid) {
        QueryWrapper<UserWechatAuth> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("uid", uid).eq("app_env", getCurrentAppEnv());
        return userWechatAuthEntityService.count(queryWrapper) > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public void unbindWechatAccount(String uid) throws StatusFailException {
        QueryWrapper<UserWechatAuth> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("uid", uid).eq("app_env", getCurrentAppEnv());
        UserWechatAuth bindInfo = userWechatAuthEntityService.getOne(queryWrapper, false);
        if (bindInfo == null) {
            throw new StatusFailException("当前账号未绑定微信，无需解绑！");
        }
        boolean removed = userWechatAuthEntityService.remove(queryWrapper);
        if (!removed) {
            throw new StatusFailException("微信解绑失败，请稍后重试！");
        }
    }
}
