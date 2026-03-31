package com.tianshu.admin.service;

import com.tianshu.dao.entity.LogicalApi;
import com.tianshu.dao.entity.RouteMapping;
import com.tianshu.dao.mapper.LogicalApiMapper;
import com.tianshu.dao.mapper.RouteMappingMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 逻辑接口管理服务层
 */
@Service
public class LogicalApiService {

    private static final Logger logger = LoggerFactory.getLogger(LogicalApiService.class);

    @Autowired
    private LogicalApiMapper logicalApiMapper;

    @Autowired
    private RouteMappingMapper routeMappingMapper;

    /**
     * 根据 ID 查询逻辑接口
     */
    public LogicalApi getById(Long id) {
        logger.info("查询逻辑接口，ID={}", id);
        return logicalApiMapper.selectById(id);
    }

    /**
     * 根据项目编码和逻辑 CODE 查询路由映射
     */
    public List<RouteMapping> getRouteMappingsByLogicalCode(String projectCode, String logicalCode) {
        logger.info("查询路由映射，projectCode={}, logicalCode={}", projectCode, logicalCode);
        return routeMappingMapper.selectByLogicalCode(projectCode, logicalCode);
    }

    /**
     * 根据项目编码和逻辑 CODE 查询
     */
    public LogicalApi getByProjectCodeAndLogicalCode(String projectCode, String logicalCode) {
        logger.info("查询逻辑接口，projectCode={}, logicalCode={}", projectCode, logicalCode);
        return logicalApiMapper.selectByProjectCodeAndLogicalCode(projectCode, logicalCode);
    }

    /**
     * 分页查询逻辑接口
     */
    public Map<String, Object> listByPage(String projectCode, Integer pageNum, Integer pageSize,
                                          String logicalCode, String apiName) {
        logger.info("分页查询逻辑接口，projectCode={}, pageNum={}, pageSize={}", projectCode, pageNum, pageSize);
        
        int offset = (pageNum - 1) * pageSize;
        List<LogicalApi> list = logicalApiMapper.selectByPage(
            projectCode, logicalCode, apiName, offset, pageSize);
        int total = logicalApiMapper.count(projectCode, logicalCode, apiName);

        // 为每个逻辑接口统计绑定的映射数量
        for (LogicalApi api : list) {
            int targetCount = routeMappingMapper.countByLogicalCode(projectCode, api.getLogicalCode());
            api.setTargetCount(targetCount);
            logger.debug("逻辑接口 {} 绑定的映射数量：{}", api.getLogicalCode(), targetCount);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total);
        return result;
    }

    /**
     * 保存逻辑接口及路由映射（聚合保存）
     */
    @Transactional(rollbackFor = Exception.class)
    public int save(LogicalApi logicalApi, List<RouteMapping> routeMappings) {
        logger.info("保存逻辑接口及路由映射，logicalCode={}, 路由数量={}", 
            logicalApi.getLogicalCode(), routeMappings != null ? routeMappings.size() : 0);
        
        // 检查逻辑 CODE 是否已存在
        LogicalApi existing = logicalApiMapper.selectByProjectCodeAndLogicalCode(
            logicalApi.getProjectCode(), logicalApi.getLogicalCode());
        
        if (existing != null && !existing.getId().equals(logicalApi.getId())) {
            throw new RuntimeException("逻辑 CODE 已存在：" + logicalApi.getLogicalCode());
        }
        
        // 设置默认值
        if (logicalApi.getIsAsync() == null) {
            logicalApi.setIsAsync(0);
        }
        if (logicalApi.getIsRetry() == null) {
            logicalApi.setIsRetry(0);
        }
        if (logicalApi.getMaxRetryCount() == null) {
            logicalApi.setMaxRetryCount(0);
        }
        if (logicalApi.getIsMock() == null) {
            logicalApi.setIsMock(0);
        }
        if (logicalApi.getStatus() == null) {
            logicalApi.setStatus(1);
        }
        
        // 保存或更新逻辑接口
        int result;
        if (logicalApi.getId() == null) {
            logger.info("新增逻辑接口");
            result = logicalApiMapper.insert(logicalApi);
        } else {
            logger.info("更新逻辑接口");
            result = logicalApiMapper.update(logicalApi);
        }
        
        // 删除旧的路由映射
        if (logicalApi.getId() != null) {
            logger.info("删除旧的路由映射，logicalCode={}", logicalApi.getLogicalCode());
            routeMappingMapper.deleteByLogicalCode(logicalApi.getProjectCode(), logicalApi.getLogicalCode());
        }
        
        // 保存新的路由映射
        if (routeMappings != null && !routeMappings.isEmpty()) {
            logger.info("保存 {} 条路由映射", routeMappings.size());
            for (RouteMapping mapping : routeMappings) {
                mapping.setProjectCode(logicalApi.getProjectCode());
                mapping.setLogicalCode(logicalApi.getLogicalCode());
                if (mapping.getStatus() == null) {
                    mapping.setStatus(1);
                }
                routeMappingMapper.insert(mapping);
            }
        }
        
        logger.info("保存逻辑接口及路由映射成功");
        return result;
    }

    /**
     * 删除逻辑接口（级联删除路由映射）
     */
    @Transactional(rollbackFor = Exception.class)
    public int delete(Long id) {
        logger.info("删除逻辑接口，ID={}", id);
        
        LogicalApi logicalApi = logicalApiMapper.selectById(id);
        if (logicalApi == null) {
            throw new RuntimeException("逻辑接口不存在：" + id);
        }
        
        // 级联删除路由映射
        routeMappingMapper.deleteByLogicalCode(logicalApi.getProjectCode(), logicalApi.getLogicalCode());
        
        // 删除逻辑接口
        return logicalApiMapper.deleteById(id);
    }
}
