package top.hcode.hoj.pojo.vo;

import lombok.Data;

import java.io.Serializable;

@Data
public class WechatOauthFinalizeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * BOUND: 已绑定并完成登录
     * NEED_BIND: 首次登录需绑定学号
     */
    private String status;

    private String ticket;

    private String redirect;

    private UserInfoVO userInfo;
}
