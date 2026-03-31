package com.tianshu.dao.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 策略模板实体类
 * 
 * @author tianshu
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class StrategyTemplate extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 项目编码
     */
    private String projectCode;

    /**
     * 策略 Code
     */
    private String strategyCode;

    /**
     * 策略名称
     */
    private String strategyName;

    /**
     * 策略类型 (PRE/POST/ROUTE)
     */
    private String strategyType;

    /**
     * 脚本语言 (Groovy/JavaScript/Python)
     */
    private String scriptLanguage;

    /**
     * 脚本内容
     */
    private String scriptContent;

    /**
     * 参数 Schema(JSON 格式) - 允许为空
     */
    private String paramSchemaJson;

    /**
     * 描述信息
     */
    private String description;

    /**
     * 状态 (0-停用，1-启用)
     */
    private Integer status;

    /**
     * 逻辑删除 (0-正常，1-删除)
     */
    private Integer isDeleted;
}
