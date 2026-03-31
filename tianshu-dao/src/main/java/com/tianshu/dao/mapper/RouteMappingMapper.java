package com.tianshu.dao.mapper;

import com.tianshu.dao.entity.RouteMapping;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 路由映射 Mapper
 */
@Mapper
public interface RouteMappingMapper extends BaseMapper {

    /**
     * 根据 ID 查询路由映射
     */
    RouteMapping selectById(@Param("id") Long id);

    /**
     * 根据项目编码和映射 CODE 查询
     */
    RouteMapping selectByProjectCodeAndMappingCode(@Param("projectCode") String projectCode,
                                                     @Param("mappingCode") String mappingCode);

    /**
     * 根据逻辑接口 CODE 查询所有路由映射 (按优先级降序)
     */
    List<RouteMapping> selectByLogicalCode(@Param("projectCode") String projectCode,
                                            @Param("logicalCode") String logicalCode);

    /**
     * 统计指定逻辑接口的路由映射数量
     */
    int countByLogicalCode(@Param("projectCode") String projectCode,
                           @Param("logicalCode") String logicalCode);

    /**
     * 分页查询路由映射
     */
    List<RouteMapping> selectByPage(@Param("projectCode") String projectCode,
                                     @Param("logicalCode") String logicalCode,
                                     @Param("mappingCode") String mappingCode,
                                     @Param("offset") int offset,
                                     @Param("limit") int limit);

    /**
     * 查询总数
     */
    int count(@Param("projectCode") String projectCode,
              @Param("logicalCode") String logicalCode,
              @Param("mappingCode") String mappingCode);

    /**
     * 插入路由映射
     */
    int insert(RouteMapping entity);

    /**
     * 更新路由映射
     */
    int update(RouteMapping entity);

    /**
     * 根据 ID 逻辑删除
     */
    int deleteById(@Param("id") Long id);

    /**
     * 根据逻辑接口 CODE 批量删除
     */
    int deleteByLogicalCode(@Param("projectCode") String projectCode,
                            @Param("logicalCode") String logicalCode);
}
