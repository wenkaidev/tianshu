package com.tianshu.dao.mapper;

import com.tianshu.dao.entity.BaseEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 基础 Mapper 接口示例
 * 
 * @author tianshu
 */
@Mapper
public interface BaseMapper<T extends BaseEntity> {

    /**
     * 根据 ID 查询
     * @param id 主键 ID
     * @return 实体对象
     */
    T selectById(@Param("id") Long id);

    /**
     * 查询所有记录
     * @return 实体列表
     */
    List<T> selectAll();

    /**
     * 插入记录
     * @param entity 实体对象
     * @return 影响行数
     */
    int insert(T entity);

    /**
     * 更新记录
     * @param entity 实体对象
     * @return 影响行数
     */
    int update(T entity);

    /**
     * 删除记录
     * @param id 主键 ID
     * @return 影响行数
     */
    int deleteById(@Param("id") Long id);
}
