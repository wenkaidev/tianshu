package com.tianshu.dao.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 路由映射实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RouteMapping extends BaseEntity {

    private static final long serialVersionUID = 1L;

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
     * 执行策略链 (有序数组，包含策略 CODE、类型 PRE/POST 及参数)
     */
    private String strategyChainJson;

    /**
     * 逻辑接口响应报文模板 (支持 ${} 变量注入)
     */
    private String responseTemplate;

    /**
     * 映射启用状态 (0-停用，1-启用)
     */
    private Integer status;
}
