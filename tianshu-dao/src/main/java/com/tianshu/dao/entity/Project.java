package com.tianshu.dao.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 天枢项目实体类
 * 
 * @author tianshu
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class Project extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 项目编码 (全局唯一)
     */
    private String projectCode;

    /**
     * 项目名称
     */
    private String projectName;

    /**
     * 项目描述
     */
    private String description;

    /**
     * 逻辑删除 (0-正常，1-删除)
     */
    private Integer isDeleted;
}
