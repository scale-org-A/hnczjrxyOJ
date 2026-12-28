package top.hcode.hoj.pojo.bo;

import lombok.Data;

import java.io.Serializable;

@Data
public class WechatOauthTicketBO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String unionid;

    private String openid;

    private String redirect;
}
