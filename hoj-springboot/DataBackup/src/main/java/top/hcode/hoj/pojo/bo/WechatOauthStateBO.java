package top.hcode.hoj.pojo.bo;

import lombok.Data;

import java.io.Serializable;

@Data
public class WechatOauthStateBO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String redirect;
}
