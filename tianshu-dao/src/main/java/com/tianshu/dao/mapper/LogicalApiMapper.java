package com.tianshu.dao.mapper;

import com.tianshu.dao.entity.LogicalApi;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 逻辑接口 Mapper
 */
@Mapper
public interface LogicalApiMapper extends BaseMapper {

    /**
     * 根据 ID 查询逻辑接口
     */
    LogicalApi selectById(@Param("id") Long id);

    /**
     * 根据项目编码和逻辑 CODE 查询
     */
    LogicalApi selectByProjectCodeAndLogicalCode(@Param("projectCode") String projectCode, 
                                                  @Param("logicalCode") String logicalCode);

    /**
     * 根据逻辑 CODE 查询（支持跨项目）
     * @param logicalCode 逻辑接口编码
     * @return 所有匹配的逻辑接口列表
     */
    List<LogicalApi> selectByLogicalCode(@Param("logicalCode") String logicalCode);

    /**
     * 查询所有逻辑接口（不过滤已删除）
     * @return 所有逻辑接口列表
     */
    List<LogicalApi> selectAll();

    /**
     * 分页查询逻辑接口
     */
    List<LogicalApi> selectByPage(@Param("projectCode") String projectCode,
                                   @Param("logicalCode") String logicalCode,
                                   @Param("apiName") String apiName,
                                   @Param("offset") int offset,
                                   @Param("limit") int limit);

    /**
     * 查询总数
     */
    int count(@Param("projectCode") String projectCode,
              @Param("logicalCode") String logicalCode,
              @Param("apiName") String apiName);

    /**
     * 插入逻辑接口
     */
    int insert(LogicalApi entity);

    /**
     * 更新逻辑接口
     */
    int update(LogicalApi entity);

    /**
     * 根据 ID 逻辑删除
     */
    int deleteById(@Param("id") Long id);

    /**
     * 根据项目编码和逻辑 CODE 逻辑删除
     */
    int deleteByProjectCodeAndLogicalCode(@Param("projectCode") String projectCode,
                                           @Param("logicalCode") String logicalCode);
}
