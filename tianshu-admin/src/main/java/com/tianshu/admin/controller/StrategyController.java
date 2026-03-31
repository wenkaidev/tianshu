package com.tianshu.admin.controller;

import com.tianshu.common.result.Result;
import com.tianshu.dao.entity.StrategyTemplate;
import com.tianshu.dao.mapper.StrategyTemplateMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 策略引擎管理 Controller
 * 
 * @author TianShu
 * @since 2026-03-23
 */
@RestController
@RequestMapping("/api/strategy")
public class StrategyController {

    @Autowired
    private StrategyTemplateMapper strategyTemplateMapper;

    /**
     * 保存策略（新增或编辑）
     */
    @PostMapping("/save")
    public Result<Map<String, Object>> save(@RequestBody Map<String, Object> request) {
        try {
            // 调试：打印接收到的所有参数
            System.out.println("=== 接收到的请求参数 ===");
            request.forEach((key, value) -> 
                System.out.println(key + " = " + value + " (类型：" + (value != null ? value.getClass().getSimpleName() : "null") + ")")
            );
            
            // 构建实体对象
            StrategyTemplate template = new StrategyTemplate();
            
            // 设置基本字段
            template.setProjectCode((String) request.get("projectCode"));
            template.setStrategyCode((String) request.get("strategyCode"));
            template.setStrategyName((String) request.get("strategyName"));
            template.setStrategyType((String) request.get("strategyType"));
            template.setScriptLanguage((String) request.get("scriptLanguage"));
            template.setScriptContent((String) request.get("scriptContent"));
            template.setDescription((String) request.get("description"));
            
            // 处理 paramSchemaJson - 如果是空字符串、null 或 undefined 则设为 null
            Object paramSchemaJsonObj = request.get("paramSchemaJson");
            if (paramSchemaJsonObj == null) {
                template.setParamSchemaJson(null);
            } else {
                String paramSchemaJson = paramSchemaJsonObj.toString();
                if (paramSchemaJson.trim().isEmpty()) {
                    template.setParamSchemaJson(null);
                } else {
                    template.setParamSchemaJson(paramSchemaJson);
                }
            }
            
            // 设置状态
            String statusStr = (String) request.get("status");
            template.setStatus(statusStr != null && "1".equals(statusStr) ? 1 : 0);
            
            // 判断是新增还是更新
            Long id = request.get("id") != null ? Long.valueOf(request.get("id").toString()) : null;
            int result;
            if (id == null) {
                // 新增
                result = strategyTemplateMapper.insert(template);
            } else {
                // 更新
                template.setId(id);
                result = strategyTemplateMapper.update(template);  // 使用 update 而不是 updateById
            }
            
            Map<String, Object> data = new HashMap<>();
            data.put("id", template.getId());
            data.put("message", "保存成功");
            
            return Result.success(data);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("保存失败：" + e.getMessage());
        }
    }

    /**
     * 查询策略列表
     */
    @GetMapping("/list")
    public Result<Map<String, Object>> list(
            @RequestParam(required = false) String strategyCode,
            @RequestParam(required = false) String strategyName,
            @RequestParam(required = false) String strategyType,
            @RequestParam(defaultValue = "1") Integer currentPage,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        
        // TODO: 实际业务逻辑待实现
        // 这里返回模拟数据
        
        Map<String, Object> data = new HashMap<>();
        data.put("list", new HashMap<>());
        data.put("total", 0);
        
        return Result.success(data);
    }

    /**
     * 删除策略
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        // TODO: 实际业务逻辑待实现
        
        return Result.success(null);
    }

    /**
     * 获取策略详情
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        // TODO: 实际业务逻辑待实现
        
        Map<String, Object> data = new HashMap<>();
        return Result.success(data);
    }
}
