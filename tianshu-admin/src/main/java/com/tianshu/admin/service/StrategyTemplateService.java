package com.tianshu.admin.service;

import com.tianshu.dao.entity.StrategyTemplate;
import com.tianshu.dao.mapper.StrategyTemplateMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 策略模板管理服务层
 */
@Service
public class StrategyTemplateService {

    private static final Logger logger = LoggerFactory.getLogger(StrategyTemplateService.class);

    @Autowired
    private StrategyTemplateMapper strategyTemplateMapper;

    /**
     * 根据 ID 查询策略模板
     */
    public StrategyTemplate getById(Long id) {
        return strategyTemplateMapper.selectById(id);
    }

    /**
     * 根据项目编码和策略 CODE 查询
     */
    public StrategyTemplate getByProjectCodeAndStrategyCode(String projectCode, String strategyCode) {
        return strategyTemplateMapper.selectByProjectCodeAndStrategyCode(projectCode, strategyCode);
    }

    /**
     * 分页查询策略模板
     */
    public Map<String, Object> listByPage(String projectCode, Integer pageNum, Integer pageSize,
                                          String strategyCode, String strategyName, String strategyType) {
        int offset = (pageNum - 1) * pageSize;
        List<StrategyTemplate> list = strategyTemplateMapper.selectByPage(
            projectCode, strategyCode, strategyName, strategyType, offset, pageSize);
        int total = strategyTemplateMapper.count(projectCode, strategyCode, strategyName, strategyType);

        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total);
        return result;
    }

    /**
     * 新增策略模板
     */
    public int save(StrategyTemplate strategyTemplate) {
        logger.info("[Service] 开始保存策略模板：{}", strategyTemplate.getStrategyCode());
        
        // 检查策略 CODE 是否已存在
        StrategyTemplate existing = strategyTemplateMapper.selectByProjectCodeAndStrategyCode(
            strategyTemplate.getProjectCode(), strategyTemplate.getStrategyCode());
        if (existing != null) {
            logger.error("[Service] 策略 CODE 已存在：{}", strategyTemplate.getStrategyCode());
            throw new RuntimeException("策略 CODE 已存在：" + strategyTemplate.getStrategyCode());
        }
        
        // 设置默认值
        if (strategyTemplate.getScriptLanguage() == null) {
            strategyTemplate.setScriptLanguage("GROOVY");
        }
        if (strategyTemplate.getStatus() == null) {
            strategyTemplate.setStatus(1);
        }
        
        logger.info("[Service] 执行插入操作，paramSchemaJson={}", strategyTemplate.getParamSchemaJson());
        int result = strategyTemplateMapper.insert(strategyTemplate);
        logger.info("[Service] 插入成功，影响行数={}", result);
        return result;
    }

    /**
     * 更新策略模板
     */
    public int update(StrategyTemplate strategyTemplate) {
        // 检查策略模板是否存在
        StrategyTemplate existing = strategyTemplateMapper.selectById(strategyTemplate.getId());
        if (existing == null) {
            throw new RuntimeException("策略模板不存在：" + strategyTemplate.getId());
        }
        
        // 如果修改了策略 CODE，需要检查新 CODE 是否已被占用
        if (!existing.getStrategyCode().equals(strategyTemplate.getStrategyCode())) {
            StrategyTemplate duplicate = strategyTemplateMapper.selectByProjectCodeAndStrategyCode(
                strategyTemplate.getProjectCode(), strategyTemplate.getStrategyCode());
            if (duplicate != null && !duplicate.getId().equals(strategyTemplate.getId())) {
                throw new RuntimeException("策略 CODE 已被占用：" + strategyTemplate.getStrategyCode());
            }
        }
        
        return strategyTemplateMapper.update(strategyTemplate);
    }

    /**
     * 删除策略模板（逻辑删除）
     */
    public int delete(Long id) {
        return strategyTemplateMapper.deleteById(id);
    }
}
