package com.tianshu.admin.service;

import com.tianshu.dao.entity.PhysicalApi;
import com.tianshu.dao.mapper.PhysicalApiMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 物理接口管理服务层
 * 
 * @author tianshu
 */
@Service
public class PhysicalApiService {

    @Autowired
    private PhysicalApiMapper physicalApiMapper;

    /**
     * 根据 ID 查询物理接口
     */
    public PhysicalApi getById(Long id) {
        return physicalApiMapper.selectById(id);
    }

    /**
     * 根据项目编码和物理 CODE 查询
     */
    public PhysicalApi getByProjectCodeAndPhysicalCode(String projectCode, String physicalCode) {
        return physicalApiMapper.selectByProjectCodeAndPhysicalCode(projectCode, physicalCode);
    }

    /**
     * 分页查询物理接口
     * @param projectCode 项目编码
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @param physicalCode 物理 CODE(模糊搜索)
     * @param apiName 接口名称 (模糊搜索)
     * @param protocolType 协议类型
     * @return 分页数据
     */
    public Map<String, Object> listByPage(String projectCode, Integer pageNum, Integer pageSize, 
                                          String physicalCode, String apiName, String protocolType) {
        int offset = (pageNum - 1) * pageSize;
        List<PhysicalApi> list = physicalApiMapper.selectByPage(projectCode, physicalCode, apiName, 
                                                                protocolType, offset, pageSize);
        int total = physicalApiMapper.count(projectCode, physicalCode, apiName, protocolType);

        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total);
        return result;
    }

    /**
     * 新增物理接口
     */
    public int save(PhysicalApi physicalApi) {
        // 检查物理 CODE 是否已存在
        PhysicalApi existing = physicalApiMapper.selectByProjectCodeAndPhysicalCode(
            physicalApi.getProjectCode(), physicalApi.getPhysicalCode());
        if (existing != null) {
            throw new RuntimeException("物理 CODE 已存在：" + physicalApi.getPhysicalCode());
        }
        
        // 设置默认值
        if (physicalApi.getIsMock() == null) {
            physicalApi.setIsMock(0);
        }
        if (physicalApi.getConnectTimeoutMs() == null) {
            physicalApi.setConnectTimeoutMs(3000);
        }
        if (physicalApi.getReadTimeoutMs() == null) {
            physicalApi.setReadTimeoutMs(5000);
        }
        if (physicalApi.getTcpCharset() == null) {
            physicalApi.setTcpCharset("UTF-8");
        }
        
        return physicalApiMapper.insert(physicalApi);
    }

    /**
     * 更新物理接口
     */
    public int update(PhysicalApi physicalApi) {
        // 检查物理接口是否存在
        PhysicalApi existing = physicalApiMapper.selectById(physicalApi.getId());
        if (existing == null) {
            throw new RuntimeException("物理接口不存在：" + physicalApi.getId());
        }
        
        // 如果修改了物理 CODE，需要检查新 CODE 是否已被占用
        if (!existing.getPhysicalCode().equals(physicalApi.getPhysicalCode())) {
            PhysicalApi duplicate = physicalApiMapper.selectByProjectCodeAndPhysicalCode(
                physicalApi.getProjectCode(), physicalApi.getPhysicalCode());
            if (duplicate != null && !duplicate.getId().equals(physicalApi.getId())) {
                throw new RuntimeException("物理 CODE 已被占用：" + physicalApi.getPhysicalCode());
            }
        }
        
        return physicalApiMapper.update(physicalApi);
    }

    /**
     * 删除物理接口（逻辑删除）
     */
    public int delete(Long id) {
        return physicalApiMapper.deleteById(id);
    }

    /**
     * 根据项目编码和物理 CODE 删除（逻辑删除）
     */
    public int deleteByProjectCodeAndPhysicalCode(String projectCode, String physicalCode) {
        return physicalApiMapper.deleteByProjectCodeAndPhysicalCode(projectCode, physicalCode);
    }
}
