package com.tianshu.dao.mapper;

import com.tianshu.dao.entity.StrategyTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 策略模板 Mapper 接口
 */
@Mapper
public interface StrategyTemplateMapper extends BaseMapper<StrategyTemplate> {

    /**
     * 根据项目编码和策略 CODE 查询
     */
    StrategyTemplate selectByProjectCodeAndStrategyCode(
        @Param("projectCode") String projectCode, 
        @Param("strategyCode") String strategyCode);

    /**
     * 分页查询策略模板
     */
    List<StrategyTemplate> selectByPage(
        @Param("projectCode") String projectCode,
        @Param("strategyCode") String strategyCode,
        @Param("strategyName") String strategyName,
        @Param("strategyType") String strategyType,
        @Param("offset") int offset,
        @Param("limit") int limit);

    /**
     * 查询总数
     */
    int count(
        @Param("projectCode") String projectCode,
        @Param("strategyCode") String strategyCode,
        @Param("strategyName") String strategyName,
        @Param("strategyType") String strategyType);
}
