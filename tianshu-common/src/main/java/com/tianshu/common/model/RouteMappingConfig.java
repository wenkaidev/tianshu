package com.tianshu.common.model;

import lombok.Data;
import java.io.Serializable;
import java.util.List;

/**
 * 路由映射配置（缓存载体类）
 * 用于 Router 模块内存缓存，包含策略链和物理 API 配置
 */
@Data
public class RouteMappingConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 ID
     */
    private Long id;

    /**
     * 所属项目编码
     */
    private String projectCode;

    /**
     * 映射关系唯一标识 (如：RULE_WX_VIP)
     */
    private String mappingCode;

    /**
     * 映射规则名称
     */
    private String mappingName;

    /**
     * 逻辑接口 CODE
     */
    private String logicalCode;

    /**
     * 物理接口 CODE
     */
    private String physicalCode;

    /**
     * 路由匹配优先级 (数字越大越优先)
     */
    private Integer priority;

    /**
     * 路由条件脚本 (Groovy, 返回 Boolean)
     */
    private String routeConditionScript;

    /**
     * 前置策略列表
     */
    private List<StrategyConfig> preStrategies;

    /**
     * 后置策略列表
     */
    private List<StrategyConfig> postStrategies;

    /**
     * 逻辑接口响应报文模板 (支持 ${} 变量注入)
     */
    private String responseTemplate;

    /**
     * 映射启用状态 (0-停用，1-启用)
     */
    private Integer status;

    /**
     * 关联的物理 API 配置
     */
    private PhysicalApiConfig physicalApi;
}
