package com.tianshu.dao.mapper;

import com.tianshu.dao.entity.Project;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 项目 Mapper 接口
 * 
 * @author tianshu
 */
@Mapper
public interface ProjectMapper {

    /**
     * 根据 ID 查询项目
     * @param id 主键 ID
     * @return 项目信息
     */
    Project selectById(@Param("id") Long id);

    /**
     * 根据项目编码查询
     * @param projectCode 项目编码
     * @return 项目信息
     */
    Project selectByProjectCode(@Param("projectCode") String projectCode);

    /**
     * 查询所有项目（未删除的）
     * @return 项目列表
     */
    List<Project> selectAll();

    /**
     * 分页查询项目
     * @param offset 偏移量
     * @param limit 每页数量
     * @return 项目列表
     */
    List<Project> selectByPage(@Param("offset") Integer offset, @Param("limit") Integer limit);

    /**
     * 查询项目总数
     * @return 总数
     */
    int count();

    /**
     * 插入项目
     * @param project 项目信息
     * @return 影响行数
     */
    int insert(Project project);

    /**
     * 更新项目
     * @param project 项目信息
     * @return 影响行数
     */
    int update(Project project);

    /**
     * 逻辑删除项目
     * @param id 主键 ID
     * @return 影响行数
     */
    int deleteById(@Param("id") Long id);

    /**
     * 根据项目编码逻辑删除
     * @param projectCode 项目编码
     * @return 影响行数
     */
    int deleteByProjectCode(@Param("projectCode") String projectCode);
}
