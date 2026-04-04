package com.tianshu.router.controller;

import com.tianshu.common.enums.TianShuStatusEnum;
import com.tianshu.common.result.Result;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.context.TianShuContextHolder;
import com.tianshu.router.core.engine.TianShuEngine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.PostMapping;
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
    public CompletableFuture<Result<Object>> handleRequest(HttpServletRequest request) throws IOException {
        
        // 1. 组装初始的 TianShuContext
        TianShuContext context = TianShuContext.init();
        context.setClientIp(request.getRemoteAddr());
        context.setGatewayIp();
        context.setRequestMethod(request.getMethod());
        context.setRequestPath(request.getRequestURI());

        //  2：所有的 HTTP Headers
        Map<String, String> headerMap = new HashMap<>();
        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames != null && headerNames.hasMoreElements()) {
            String headerName = headerNames.nextElement();
            headerMap.put(headerName, request.getHeader(headerName));
        }
        context.setRequestHeaders(headerMap);
        log.info("[TianShu] 请求头：{}", headerMap);

        // 3：提取请求正文 (Body)
        // 利用 Spring 的工具类，直接将底层的 InputStream 拷贝成 UTF-8 字符串
        String requestBody = StreamUtils.copyToString(request.getInputStream(), StandardCharsets.UTF_8);
        context.setPlatformReqBody(requestBody);

        // 记录请求信息
        log.info("[TianShu] 收到请求：{} {} \nBody: {}", request.getMethod(), request.getRequestURI(), context.getPlatformReqBody());

        // 2. 将 Context 设置到 ThreadLocal，确保后续过滤器能访问
        TianShuContextHolder.setContext(context);
        
        try {
            // 3. 将 Context 交给网关引擎处理，拿到 Future
            CompletableFuture<TianShuContext> engineFuture = tianShuEngine.process(context);

            // 4. 核心转换：将引擎返回的 Context，转换为 Result 对象，然后直接 return！
            return engineFuture.thenApply(finalContext -> {
            
            // a. 构建响应报文
            Object responseBody = finalContext.getPlatformRespBody();
            
            // b. 根据网关的执行状态，决定 HTTP 状态码
            int httpStatus = TianShuStatusEnum.getHttpStatusByCode(finalContext.getStatusCode());
            
            // c. 判断是否成功，构建 Result 对象
            Result<Object> result;
            if (httpStatus >= 200 && httpStatus < 300) {
                result = Result.success(responseBody);
            } else {
                result = Result.error(httpStatus, finalContext.getErrorMsg(), responseBody);
            }

            // d. 记录响应信息
            log.info("[TianShu-Router] 请求完成：{} {}, 状态：{}, HTTP: {}, 耗时：{}ms",
                    finalContext.getTraceId(),
                    finalContext.getRequestPath(),
                    finalContext.getStatusCode(),
                    httpStatus,
                    finalContext.getCostTime());

            // e. 返回给 Spring MVC，Spring 会负责把它写入底层的 TCP Socket 发给客户端
            return result;
            });
        } finally {
            // 重要：主线程清理 ThreadLocal，防止内存泄漏
            TianShuContextHolder.clearContext();
        }
    }



}
