package top.hcode.hoj.pojo.vo;

import io.swagger.annotations.ApiModel;
import lombok.Data;

import java.io.Serializable;

/**
 * (Configuration)实体类
 *
 * @author makejava
 * @since 2025-04-23 09:26:38
 */
@Data
@ApiModel(value="Configuration对象", description="配置项")
public class ConfigurationVO implements Serializable {
    private static final long serialVersionUID = 445955578064150945L;
/**
     * 主键
     */
    private Integer id;

    /** 配置项名称**/
    private String name;


/**
     * 配置项编码
     */
    private String code;
/**
     * 父级配置项编码
     */
    private String parentCode;
/**
     * 配置项的值
     */
    private String value;
/**
     * 说明
     */
    private String remark;



}

