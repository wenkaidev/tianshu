package com.tianshu.dao.mapper;

import com.tianshu.dao.entity.PhysicalApi;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 物理接口 Mapper 接口
 * 
 * @author tianshu
 */
@Mapper
public interface PhysicalApiMapper {

    /**
     * 根据 ID 查询物理接口
     * @param id 主键 ID
     * @return 物理接口信息
     */
    PhysicalApi selectById(@Param("id") Long id);

    /**
     * 根据项目编码和物理 CODE 查询
     * @param projectCode 项目编码
     * @param physicalCode 物理接口 CODE
     * @return 物理接口信息
     */
    PhysicalApi selectByProjectCodeAndPhysicalCode(@Param("projectCode") String projectCode, 
                                                    @Param("physicalCode") String physicalCode);

    /**
     * 分页查询物理接口 (带搜索条件)
     * @param projectCode 项目编码
     * @param physicalCode 物理 CODE(模糊搜索)
     * @param apiName 接口名称 (模糊搜索)
     * @param protocolType 协议类型
     * @param offset 偏移量
     * @param limit 每页数量
     * @return 物理接口列表
     */
    List<PhysicalApi> selectByPage(@Param("projectCode") String projectCode,
                                   @Param("physicalCode") String physicalCode,
                                   @Param("apiName") String apiName,
                                   @Param("protocolType") String protocolType,
                                   @Param("offset") Integer offset, 
                                   @Param("limit") Integer limit);

    /**
     * 查询物理接口总数 (带搜索条件)
     * @param projectCode 项目编码
     * @param physicalCode 物理 CODE(模糊搜索)
     * @param apiName 接口名称 (模糊搜索)
     * @param protocolType 协议类型
     * @return 总数
     */
    int count(@Param("projectCode") String projectCode,
              @Param("physicalCode") String physicalCode,
              @Param("apiName") String apiName,
              @Param("protocolType") String protocolType);

    /**
     * 插入物理接口
     * @param physicalApi 物理接口信息
     * @return 影响行数
     */
    int insert(PhysicalApi physicalApi);

    /**
     * 更新物理接口
     * @param physicalApi 物理接口信息
     * @return 影响行数
     */
    int update(PhysicalApi physicalApi);

    /**
     * 根据 ID 逻辑删除物理接口
     * @param id 主键 ID
     * @return 影响行数
     */
    int deleteById(@Param("id") Long id);

    /**
     * 根据项目编码和物理 CODE 逻辑删除
     * @param projectCode 项目编码
     * @param physicalCode 物理接口 CODE
     * @return 影响行数
     */
    int deleteByProjectCodeAndPhysicalCode(@Param("projectCode") String projectCode, 
                                           @Param("physicalCode") String physicalCode);
}
