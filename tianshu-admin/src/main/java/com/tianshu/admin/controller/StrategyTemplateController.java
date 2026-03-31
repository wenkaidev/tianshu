package com.tianshu.admin.controller;

import com.tianshu.admin.service.StrategyTemplateService;
import com.tianshu.common.result.Result;
import com.tianshu.dao.entity.StrategyTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 策略模板管理 Controller
 */
@RestController
@RequestMapping("/api/strategy-template")
public class StrategyTemplateController {

    private static final Logger logger = LoggerFactory.getLogger(StrategyTemplateController.class);

    @Autowired
    private StrategyTemplateService strategyTemplateService;

    /**
     * 保存策略模板（新增或编辑）
     */
    @PostMapping("/save")
    public Result<Map<String, Object>> save(@RequestBody Map<String, Object> request) {
        try {
            logger.info("===== 开始保存策略模板 =====");
            logger.info("请求数据：{}", request);
            
            StrategyTemplate strategyTemplate = convertToStrategyTemplate(request);
            
            logger.info("转换后的对象：projectCode={}, strategyCode={}, paramSchemaJson={}", 
                strategyTemplate.getProjectCode(), 
                strategyTemplate.getStrategyCode(),
                strategyTemplate.getParamSchemaJson());
            
            if (strategyTemplate.getId() == null) {
                logger.info("执行新增操作...");
                strategyTemplateService.save(strategyTemplate);
            } else {
                logger.info("执行更新操作...");
                strategyTemplateService.update(strategyTemplate);
            }
            
            Map<String, Object> data = new HashMap<>();
            data.put("id", strategyTemplate.getId());
            data.put("message", "保存成功");
            
            logger.info("保存成功！ID={}", strategyTemplate.getId());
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
     * 查询策略模板列表
     */
    @GetMapping("/list")
    public Result<Map<String, Object>> list(
            @RequestParam(required = false) String strategyCode,
            @RequestParam(required = false) String strategyName,
            @RequestParam(required = false) String strategyType,
            @RequestParam(defaultValue = "1") Integer currentPage,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = true) String projectCode) {
        
        logger.info("===== 开始查询策略模板列表 =====");
        logger.info("项目编码：{}", projectCode);
        logger.info("当前页：{}", currentPage);
        logger.info("每页大小：{}", pageSize);
        
        try {
            logger.info("调用 Service 层...");
            Map<String, Object> data = strategyTemplateService.listByPage(
                projectCode, currentPage, pageSize, strategyCode, strategyName, strategyType);
            
            logger.info("查询成功，返回数据：{} 项", data.size());
            return Result.success(data);
        } catch (Exception e) {
            logger.error("查询失败！异常信息：{}", e.getMessage(), e);
            return Result.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 删除策略模板
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            strategyTemplateService.delete(id);
            return Result.success(null);
        } catch (Exception e) {
            return Result.error("删除失败：" + e.getMessage());
        }
    }

    /**
     * 查询可用的策略列表（简化版，用于下拉选择）
     */
    @GetMapping("/select-list")
    public Result<Map<String, Object>> selectList(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String strategyType,
            @RequestParam(defaultValue = "1") Integer currentPage,
            @RequestParam(defaultValue = "100") Integer pageSize,
            @RequestParam(required = true) String projectCode) {
        
        logger.info("===== 开始查询可用策略列表 =====");
        logger.info("项目编码：{}", projectCode);
        logger.info("搜索关键字：{}", keyword);
        logger.info("策略类型：{}", strategyType);
        
        try {
            Map<String, Object> data = strategyTemplateService.listByPage(
                projectCode, currentPage, pageSize, null, keyword, strategyType);
            
            logger.info("查询成功，返回数据：{} 项", data.size());
            return Result.success(data);
        } catch (Exception e) {
            logger.error("查询失败！异常信息：{}", e.getMessage(), e);
            return Result.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 获取策略模板详情
     */
    @GetMapping("/{id}")
    public Result<StrategyTemplate> detail(@PathVariable Long id) {
        try {
            StrategyTemplate strategyTemplate = strategyTemplateService.getById(id);
            if (strategyTemplate == null) {
                return Result.error("策略模板不存在");
            }
            return Result.success(strategyTemplate);
        } catch (Exception e) {
            return Result.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 将 Map 转换为 StrategyTemplate 对象
     */
    @SuppressWarnings("unchecked")
    private StrategyTemplate convertToStrategyTemplate(Map<String, Object> request) {
        StrategyTemplate strategyTemplate = new StrategyTemplate();
        
        if (request.get("id") != null) {
            strategyTemplate.setId(Long.valueOf(request.get("id").toString()));
        }
        if (request.get("projectCode") != null) {
            strategyTemplate.setProjectCode(request.get("projectCode").toString());
        }
        if (request.get("strategyCode") != null) {
            strategyTemplate.setStrategyCode(request.get("strategyCode").toString());
        }
        if (request.get("strategyName") != null) {
            strategyTemplate.setStrategyName(request.get("strategyName").toString());
        }
        if (request.get("strategyType") != null) {
            strategyTemplate.setStrategyType(request.get("strategyType").toString());
        }
        if (request.get("scriptLanguage") != null) {
            strategyTemplate.setScriptLanguage(request.get("scriptLanguage").toString());
        }
        if (request.get("scriptContent") != null) {
            strategyTemplate.setScriptContent(request.get("scriptContent").toString());
        }
        if (request.get("paramSchemaJson") != null) {
            String paramSchemaJson = request.get("paramSchemaJson").toString().trim();
            // MySQL JSON 字段不能存储空字符串，如果是空字符串则设置为 null
            if (paramSchemaJson.isEmpty()) {
                strategyTemplate.setParamSchemaJson(null);
            } else {
                strategyTemplate.setParamSchemaJson(paramSchemaJson);
            }
        }
        if (request.get("description") != null) {
            String description = request.get("description").toString().trim();
            strategyTemplate.setDescription(description.isEmpty() ? null : description);
        }
        if (request.get("status") != null) {
            strategyTemplate.setStatus(Integer.valueOf(request.get("status").toString()));
        }
        
        return strategyTemplate;
    }
}
