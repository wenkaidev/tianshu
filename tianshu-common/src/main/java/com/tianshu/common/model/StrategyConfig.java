package com.tianshu.common.model;

import lombok.Data;
import java.io.Serializable;

/**
 * 策略配置（缓存载体类）
 * 用于 Router 模块内存缓存，包含脚本内容和执行参数
 */
@Data
public class StrategyConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 ID
     */
    private Long id;

    /**
     * 项目编码
     */
    private String projectCode;

    /**
     * 策略编码
     */
    private String strategyCode;

    /**
     * 策略名称
     */
    private String strategyName;

    /**
     * 策略类型 (PRE-前置处理，POST-后置处理)
     */
    private String strategyType;

    /**
     * 脚本语言类型 (GROOVY, JAVASCRIPT 等)
     */
    private String scriptLanguage;

    /**
     * 脚本正文代码
     */
    private String scriptContent;

    /**
     * 脚本所需参数的 Schema 定义 (JSON 格式)
     */
    private String paramSchemaJson;

    /**
     * 策略功能描述
     */
    private String description;

    /**
     * 状态 (0-停用，1-启用)
     */
    private Integer status;
}
