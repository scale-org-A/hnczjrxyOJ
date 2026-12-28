package top.hcode.hoj.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 微信开放平台网站应用登录配置
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "hoj.wechat")
public class WechatOauthConfig {

    /**
     * 是否启用微信登录
     */
    private Boolean enabled = false;

    /**
     * 微信开放平台网站应用 appid
     */
    private String appId;

    /**
     * 微信开放平台网站应用 secret
     */
    private String appSecret;

    /**
     * 微信回调地址（必须与开放平台配置一致）
     */
    private String callbackUrl;

    /**
     * 前端承接页面地址（例：https://oj.example.com/oauth/wechat/callback）
     */
    private String frontendCallbackUrl;

    /**
     * 当前环境标识（dev/prod）
     */
    private String appEnv = "dev";
}
