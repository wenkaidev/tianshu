package com.tianshu.router.controller;

import com.tianshu.common.enums.TianShuStatusEnum;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.engine.TianShuEngine;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 天枢网关 - 全局唯一流量入口
 * 拦截所有 HTTP 请求，统一交给 TianShuEngine 处理
 */
@Slf4j
@RestController
public class TianShuEntryController {

    @Autowired
    private TianShuEngine tianShuEngine;

    /**
     * 拦截所有进来的 HTTP 请求
     * 
     * @param request Servlet 请求对象
     * @return CompletableFuture<ResponseEntity<String>> 异步返回 HTTP 响应
     */
    @PostMapping("/**")
    public CompletableFuture<ResponseEntity<String>> handleRequest(HttpServletRequest request) throws IOException {
        
        // 1. 组装初始的 TianShuContext
        TianShuContext context = TianShuContext.init();
        context.setClientIp(request.getRemoteAddr());
        context.setRequestMethod(request.getMethod());
        context.setRequestPath(request.getRequestURI());

        //  2：榨干所有的 HTTP Headers
        Map<String, String> headerMap = new HashMap<>();
        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames != null && headerNames.hasMoreElements()) {
            String headerName = headerNames.nextElement();
            headerMap.put(headerName, request.getHeader(headerName));
        }
        context.setRequestHeaders(headerMap);

        // 3：提取请求正文 (Body)
        // 利用 Spring 的工具类，直接将底层的 InputStream 拷贝成 UTF-8 字符串
        String requestBody = StreamUtils.copyToString(request.getInputStream(), StandardCharsets.UTF_8);
        context.setPlatformReqBody(requestBody);

        // 记录请求信息
        log.info("[TianShu] 收到请求：{} {} \nBody: {}", request.getMethod(), request.getRequestURI(), context.getPlatformReqBody());

        // 2. 将 Context 交给网关引擎处理，拿到 Future
        CompletableFuture<TianShuContext> engineFuture = tianShuEngine.process(context);

        // 3. 核心转换：将引擎返回的 Context，转换为 Spring 能认识的 ResponseEntity，然后直接 return！
        return engineFuture.thenApply(finalContext -> {
            
            // a. 构建响应报文（临时实现，后续由 ResponseRenderFilter 填充真实数据）
            String responseBody = buildResponseBody(finalContext);
            
            // b. 组装 HTTP 响应头
            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.CONTENT_TYPE, "application/json;charset=UTF-8");
            
            // c. 根据网关的执行状态，决定 HTTP 状态码
            HttpStatus httpStatus = determineHttpStatus(finalContext.getStatusCode());

            // d. 记录响应信息
            log.info("[TianShu-Router] 请求完成：{} {}, 状态：{}, HTTP: {}, 耗时：{}ms",
                    finalContext.getTraceId(),
                    finalContext.getRequestPath(),
                    finalContext.getStatusCode(),
                    httpStatus.value(),
                    finalContext.getCostTime());

            // e. 返回给 Spring MVC，Spring 会负责把它写入底层的 TCP Socket 发给客户端
            return new ResponseEntity<>(responseBody, headers, httpStatus);
        });
    }

    /**
     * 根据天枢网关内部的 6 态模型，映射为标准的 HTTP 状态码
     * 
     * @param statusCode 网关状态码
     * @return HTTP 状态码
     */
    private HttpStatus determineHttpStatus(String statusCode) {
        if (StringUtils.isBlank(statusCode)) {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
        
        switch (statusCode) {
            case "SUCCESS": // 1
            case "MOCK": // 4
                return HttpStatus.OK; // 200
            case "ROUTE_MISS": // 6
                return HttpStatus.NOT_FOUND; // 404
            case "BLOCKED": // 3
                return HttpStatus.TOO_MANY_REQUESTS; // 429 (限流或黑名单)
            case "TIMEOUT": // 5
                return HttpStatus.GATEWAY_TIMEOUT; // 504
            case "ERROR": // 2
            default:
                return HttpStatus.INTERNAL_SERVER_ERROR; // 500
        }
    }

    /**
     * 构建响应报文（临时实现）
     * 
     * @param context 天枢上下文
     * @return JSON 响应报文
     */
    private String buildResponseBody(TianShuContext context) {
        // TODO: 后续由 ResponseRenderFilter 填充真实的平台响应报文
        // 这里暂时返回一个简单的 JSON 结构
        return null;
    }
}
