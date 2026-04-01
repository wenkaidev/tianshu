package com.tianshu.admin.controller;

import com.tianshu.admin.service.AdminRedisService;
import com.tianshu.admin.service.LogicalApiService;
import com.tianshu.common.result.Result;
import com.tianshu.dao.entity.LogicalApi;
import com.tianshu.dao.entity.RouteMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 逻辑接口编排管理 Controller
 */
@RestController
@RequestMapping("/api/logical-api")
public class LogicalApiController {

    private static final Logger logger = LoggerFactory.getLogger(LogicalApiController.class);

    @Autowired
    private LogicalApiService logicalApiService;

    @Autowired
    private AdminRedisService adminRedisService;

    /**
     * 保存逻辑接口及路由映射（聚合保存）
     */
    @PostMapping("/save")
    public Result<Map<String, Object>> save(@RequestBody Map<String, Object> request) {
        try {
            logger.info("===== 开始保存逻辑接口编排 =====");
            logger.info("请求数据：{}", request);
            
            // 解析逻辑接口信息
            LogicalApi logicalApi = convertToLogicalApi(request);
            
            // 解析路由映射列表
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> targets = (List<Map<String, Object>>) request.get("targets");
            List<RouteMapping> routeMappings = convertToRouteMappings(targets);
            
            // 聚合保存
            logicalApiService.save(logicalApi, routeMappings);
            
            // 发布配置更新广播，通知所有 Router 节点
            adminRedisService.publishConfigUpdate(logicalApi.getLogicalCode());
            
            Map<String, Object> data = new HashMap<>();
            data.put("id", logicalApi.getId());
            data.put("message", "保存成功");
            
            logger.info("保存逻辑接口编排成功，ID={}", logicalApi.getId());
            return Result.success(data);
        } catch (RuntimeException e) {
            logger.error("保存失败（运行时异常）: {}", e.getMessage(), e);
            return Result.error(e.getMessage());
        } catch (Exception e) {
            logger.error("保存失败（通用异常）: {}", e.getMessage(), e);
            return Result.error("保存失败：" + e.getMessage());
        }
    }

    /**
     * 查询逻辑接口列表
     */
    @GetMapping("/list")
    public Result<Map<String, Object>> list(
            @RequestParam(required = false) String logicalCode,
            @RequestParam(required = false) String apiName,
            @RequestParam(defaultValue = "1") Integer currentPage,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = true) String projectCode) {
        
        logger.info("===== 开始查询逻辑接口列表 =====");
        logger.info("项目编码：{}", projectCode);
        logger.info("当前页：{}", currentPage);
        logger.info("每页大小：{}", pageSize);
        
        try {
            Map<String, Object> data = logicalApiService.listByPage(
                projectCode, currentPage, pageSize, logicalCode, apiName);
            
            logger.info("查询成功，返回数据：{} 项", data.size());
            return Result.success(data);
        } catch (Exception e) {
            logger.error("查询失败！异常信息：{}", e.getMessage(), e);
            return Result.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 获取逻辑接口详情（包含路由映射）
     */
    @GetMapping("/detail/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        try {
            logger.info("查询逻辑接口详情，ID={}", id);
            
            LogicalApi logicalApi = logicalApiService.getById(id);
            if (logicalApi == null) {
                return Result.error("逻辑接口不存在");
            }
            
            Map<String, Object> result = new HashMap<>();
            result.put("api", logicalApi);
            
            // 查询关联的路由映射
            logger.info("查询路由映射，projectCode={}, logicalCode={}", 
                logicalApi.getProjectCode(), logicalApi.getLogicalCode());
            List<RouteMapping> routeMappings = logicalApiService.getRouteMappingsByLogicalCode(
                logicalApi.getProjectCode(), logicalApi.getLogicalCode());
            result.put("targets", routeMappings);
            
            logger.info("查询成功，路由映射数量：{}", routeMappings != null ? routeMappings.size() : 0);
            return Result.success(result);
        } catch (Exception e) {
            logger.error("查询失败！异常信息：{}", e.getMessage(), e);
            return Result.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 删除逻辑接口
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            logger.info("删除逻辑接口，ID={}", id);
            logicalApiService.delete(id);
            return Result.success(null);
        } catch (Exception e) {
            logger.error("删除失败！异常信息：{}", e.getMessage(), e);
            return Result.error("删除失败：" + e.getMessage());
        }
    }

    /**
     * 将 Map 转换为 LogicalApi 对象
     */
    private LogicalApi convertToLogicalApi(Map<String, Object> request) {
        LogicalApi logicalApi = new LogicalApi();
        
        if (request.get("id") != null) {
            logicalApi.setId(Long.valueOf(request.get("id").toString()));
        }
        if (request.get("projectCode") != null) {
            logicalApi.setProjectCode(request.get("projectCode").toString());
        }
        if (request.get("logicalCode") != null) {
            logicalApi.setLogicalCode(request.get("logicalCode").toString());
        }
        if (request.get("apiName") != null) {
            logicalApi.setApiName(request.get("apiName").toString());
        }
        if (request.get("description") != null) {
            logicalApi.setDescription(request.get("description").toString());
        }
        if (request.get("isAsync") != null) {
            logicalApi.setIsAsync(Integer.valueOf(request.get("isAsync").toString()));
        }
        if (request.get("isRetry") != null) {
            logicalApi.setIsRetry(Integer.valueOf(request.get("isRetry").toString()));
        }
        if (request.get("maxRetryCount") != null) {
            logicalApi.setMaxRetryCount(Integer.valueOf(request.get("maxRetryCount").toString()));
        }
        if (request.get("isMock") != null) {
            logicalApi.setIsMock(Integer.valueOf(request.get("isMock").toString()));
        }
        if (request.get("mockResponse") != null) {
            logicalApi.setMockResponse(request.get("mockResponse").toString());
        }
        if (request.get("status") != null) {
            logicalApi.setStatus(Integer.valueOf(request.get("status").toString()));
        }
        
        return logicalApi;
    }

    /**
     * 将 Map 列表转换为 RouteMapping 列表
     */
    @SuppressWarnings("unchecked")
    private List<RouteMapping> convertToRouteMappings(List<Map<String, Object>> targets) {
        if (targets == null || targets.isEmpty()) {
            return null;
        }
        
        return targets.stream().map(target -> {
            RouteMapping mapping = new RouteMapping();
            
            if (target.get("mappingCode") != null) {
                mapping.setMappingCode(target.get("mappingCode").toString());
            }
            if (target.get("mappingName") != null) {
                mapping.setMappingName(target.get("mappingName").toString());
            }
            if (target.get("physicalCode") != null) {
                mapping.setPhysicalCode(target.get("physicalCode").toString());
            }
            if (target.get("priority") != null) {
                mapping.setPriority(Integer.valueOf(target.get("priority").toString()));
            }
            if (target.get("routeConditionScript") != null) {
                mapping.setRouteConditionScript(target.get("routeConditionScript").toString());
            }
            if (target.get("strategyChainJson") != null) {
                mapping.setStrategyChainJson(target.get("strategyChainJson").toString());
            }
            if (target.get("responseTemplate") != null) {
                mapping.setResponseTemplate(target.get("responseTemplate").toString());
            }
            if (target.get("status") != null) {
                mapping.setStatus(Integer.valueOf(target.get("status").toString()));
            }
            
            return mapping;
        }).toList();
    }
}
