package com.tianshu.admin.controller;

import com.tianshu.admin.service.PhysicalApiService;
import com.tianshu.common.result.Result;
import com.tianshu.dao.entity.PhysicalApi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 物理接口管理 Controller
 * 
 * @author TianShu
 * @since 2026-03-20
 */
@RestController
@RequestMapping("/api/physical-api")
public class PhysicalApiController {

    @Autowired
    private PhysicalApiService physicalApiService;

    /**
     * 保存物理接口（新增或编辑）
     */
    @PostMapping("/save")
    public Result<Map<String, Object>> save(@RequestBody Map<String, Object> request) {
        try {
            // 将 Map 转换为 PhysicalApi 对象
            PhysicalApi physicalApi = convertToPhysicalApi(request);
            
            // 根据是否有 ID 判断是新增还是编辑
            if (physicalApi.getId() == null) {
                physicalApiService.save(physicalApi);
            } else {
                physicalApiService.update(physicalApi);
            }
            
            Map<String, Object> data = new HashMap<>();
            data.put("id", physicalApi.getId());
            data.put("message", "保存成功");
            
            return Result.success(data);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("保存失败：" + e.getMessage());
        }
    }

    /**
     * 查询物理接口列表
     */
    @GetMapping("/list")
    public Result<Map<String, Object>> list(
            @RequestParam(required = false) String physicalCode,
            @RequestParam(required = false) String apiName,
            @RequestParam(required = false) String protocolType,
            @RequestParam(defaultValue = "1") Integer currentPage,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = true) String projectCode) {
        
        System.out.println("===== 开始查询物理接口列表 =====");
        System.out.println("项目编码：" + projectCode);
        System.out.println("当前页：" + currentPage);
        System.out.println("每页大小：" + pageSize);
        
        try {
            System.out.println("调用 Service 层...");
            Map<String, Object> data = physicalApiService.listByPage(
                projectCode, currentPage, pageSize, physicalCode, apiName, protocolType);
            
            System.out.println("查询成功，返回数据：" + data.size() + " 项");
            return Result.success(data);
        } catch (Exception e) {
            System.err.println("查询失败！异常信息：" + e.getMessage());
            e.printStackTrace();
            return Result.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 删除物理接口
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        try {
            physicalApiService.delete(id);
            return Result.success(null);
        } catch (Exception e) {
            return Result.error("删除失败：" + e.getMessage());
        }
    }

    /**
     * 获取物理接口详情
     */
    @GetMapping("/{id}")
    public Result<PhysicalApi> detail(@PathVariable Long id) {
        try {
            PhysicalApi physicalApi = physicalApiService.getById(id);
            if (physicalApi == null) {
                return Result.error("物理接口不存在");
            }
            return Result.success(physicalApi);
        } catch (Exception e) {
            return Result.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 将 Map 转换为 PhysicalApi 对象
     */
    @SuppressWarnings("unchecked")
    private PhysicalApi convertToPhysicalApi(Map<String, Object> request) {
        PhysicalApi physicalApi = new PhysicalApi();
        
        if (request.get("id") != null) {
            physicalApi.setId(Long.valueOf(request.get("id").toString()));
        }
        if (request.get("projectCode") != null) {
            physicalApi.setProjectCode(request.get("projectCode").toString());
        }
        if (request.get("physicalCode") != null) {
            physicalApi.setPhysicalCode(request.get("physicalCode").toString());
        }
        if (request.get("apiName") != null) {
            physicalApi.setApiName(request.get("apiName").toString());
        }
        if (request.get("protocolType") != null) {
            physicalApi.setProtocolType(request.get("protocolType").toString());
        }
        if (request.get("requestUrl") != null) {
            physicalApi.setRequestUrl(request.get("requestUrl").toString());
        }
        if (request.get("httpContentType") != null) {
            physicalApi.setHttpContentType(request.get("httpContentType").toString());
        }
        if (request.get("connectTimeoutMs") != null) {
            physicalApi.setConnectTimeoutMs(Integer.valueOf(request.get("connectTimeoutMs").toString()));
        }
        if (request.get("readTimeoutMs") != null) {
            physicalApi.setReadTimeoutMs(Integer.valueOf(request.get("readTimeoutMs").toString()));
        }
        if (request.get("targetIp") != null) {
            physicalApi.setTargetIp(request.get("targetIp").toString());
        }
        if (request.get("targetPort") != null) {
            physicalApi.setTargetPort(Integer.valueOf(request.get("targetPort").toString()));
        }
        if (request.get("tcpCharset") != null) {
            physicalApi.setTcpCharset(request.get("tcpCharset").toString());
        }
        if (request.get("tcpLengthFieldLength") != null) {
            physicalApi.setTcpLengthFieldLength(Integer.valueOf(request.get("tcpLengthFieldLength").toString()));
        }
        if (request.get("tcpLengthCalcType") != null) {
            physicalApi.setTcpLengthCalcType(request.get("tcpLengthCalcType").toString());
        }
        if (request.get("customClassName") != null) {
            physicalApi.setCustomClassName(request.get("customClassName").toString());
        }
        if (request.get("requestTemplate") != null) {
            physicalApi.setRequestTemplate(request.get("requestTemplate").toString());
        }
        if (request.get("isMock") != null) {
            physicalApi.setIsMock(Integer.valueOf(request.get("isMock").toString()));
        }
        if (request.get("mockResponse") != null) {
            physicalApi.setMockResponse(request.get("mockResponse").toString());
        }
        if (request.get("serviceName") != null) {
            physicalApi.setServiceName(request.get("serviceName").toString());
        }
        if (request.get("servicePath") != null) {
            physicalApi.setServicePath(request.get("servicePath").toString());
        }
        if (request.get("registryType") != null) {
            physicalApi.setRegistryType(request.get("registryType").toString());
        }
        if (request.get("registryUrl") != null) {
            physicalApi.setRegistryUrl(request.get("registryUrl").toString());
        }
        if (request.get("nacosNamespace") != null) {
            physicalApi.setNacosNamespace(request.get("nacosNamespace").toString());
        }
        if (request.get("nacosGroup") != null) {
            physicalApi.setNacosGroup(request.get("nacosGroup").toString());
        }
        if (request.get("dubboInterface") != null) {
            physicalApi.setDubboInterface(request.get("dubboInterface").toString());
        }
        if (request.get("dubboMethod") != null) {
            physicalApi.setDubboMethod(request.get("dubboMethod").toString());
        }
        if (request.get("dubboVersion") != null) {
            physicalApi.setDubboVersion(request.get("dubboVersion").toString());
        }
        if (request.get("dubboGroup") != null) {
            physicalApi.setDubboGroup(request.get("dubboGroup").toString());
        }
        if (request.get("dubboParamTypes") != null) {
            physicalApi.setDubboParamTypes(request.get("dubboParamTypes").toString());
        }
        
        return physicalApi;
    }
}
