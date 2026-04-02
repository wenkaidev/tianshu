package com.tianshu.router.core.invoker.impl;

import com.tianshu.common.enums.ProtocolTypeEnum;
import com.tianshu.common.model.PhysicalApiConfig;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.invoker.AbstractProtocolInvoker;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 🌟 天枢 - HTTP/HTTPS 协议外呼执行器
 * 核心特性：基于 OkHttp 的全局连接池复用 + 动态接口级超时覆盖
 */
@Slf4j
@Component
public class HttpProtocolInvoker extends AbstractProtocolInvoker {

    // 1. 全局唯一的重量级 OkHttp 客户端 (自带连接池，绝对不能每次请求都 new！)
    private final OkHttpClient defaultHttpClient;

    public HttpProtocolInvoker() {
        // 初始化全局默认配置
        this.defaultHttpClient = new OkHttpClient.Builder()
                // 默认连接超时时间（握手超时，通常设短一点，如 3秒）
                .connectTimeout(3, TimeUnit.SECONDS)
                // 🌟 网关核心：配置全局连接池 (最大空闲连接 200 个，保活 5 分钟)
                .connectionPool(new ConnectionPool(200, 5, TimeUnit.MINUTES))
                // 禁用重定向，网关应将重定向报文原样透传给前端，而不是自己去追
                .followRedirects(false)
                .followSslRedirects(false)
                .build();
    }

    @Override
    public String supportProtocol() {
        return ProtocolTypeEnum.HTTP.getCode(); //  HTTP 和 HTTPS 统一用这个处理
    }

    @Override
    public String formatTargetInfo(PhysicalApiConfig physicalApi) {
        return "HTTP URL: " + physicalApi.getRequestUrl();
    }

    @Override
    protected String doInvoke(TianShuContext context, PhysicalApiConfig physicalApi, String reqBody, int timeout) throws Exception {

        String url = physicalApi.getRequestUrl();
        String method = context.getRequestMethod().toUpperCase();

        // ==========================================
        // 🌟 核心调优：动态超时时间与连接池复用
        // ==========================================
        // 注意：我们通过 defaultHttpClient.newBuilder() 创建了一个浅拷贝的 client。
        // 它与 defaultHttpClient 共享底层的 ConnectionPool，但拥有独立的读写超时时间！
        // 这是 OkHttp 最优雅的设计，完美契合“每个接口超时时间不同”的需求。
        OkHttpClient dynamicClient = defaultHttpClient.newBuilder()
                .readTimeout(physicalApi.getReadTimeoutMs(), TimeUnit.MILLISECONDS)
                .connectTimeout(timeout, TimeUnit.MILLISECONDS)
                .build();

        // ==========================================
        // 🌟 组装 HTTP 请求报文
        // ==========================================
        Request.Builder requestBuilder = new Request.Builder().url(url);

        // 1. 透传请求头 (Headers)
        Map<String, String> headers = context.getRequestHeaders();
        String contentType = "application/json; charset=utf-8"; // 默认兜底
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                String headerName = entry.getKey();
                // 剔除可能会导致网关错乱的底层 Header (如 Content-Length, Host等交由 OkHttp 自己计算)
                if (isSafeHeader(headerName)) {
                    requestBuilder.addHeader(headerName, entry.getValue());
                }
                if ("Content-Type".equalsIgnoreCase(headerName)) {
                    contentType = entry.getValue();
                }
            }
        }
        contentType = physicalApi.getHttpContentType();

        // 2. 组装请求体与 HTTP Method
        if (requiresRequestBody(method)) {
            // POST, PUT, PATCH 必须有 Body，哪怕是空的
            RequestBody okHttpBody = RequestBody.create(
                    reqBody == null ? "" : reqBody,
                    MediaType.parse(contentType)
            );
            requestBuilder.method(method, okHttpBody);
        } else {
            // GET, DELETE 等通常没有 Body (OkHttp 强制 GET 不能带 body)
            requestBuilder.method(method, null);
        }

        // ==========================================
        // 🌟 发起真实的网络 I/O (同步阻塞，线程挂起)
        // ==========================================
        Request okHttpRequest = requestBuilder.build();
        try (Response okHttpResponse = dynamicClient.newCall(okHttpRequest).execute()) {

            // 将下游系统返回的 HTTP 状态码记录到扩展字段，供后续使用（可选）
            context.getSystemExtMap().put("physicalHttpStatus", okHttpResponse.code());

            // 提取真正的响应报文
            ResponseBody responseBody = okHttpResponse.body();
            if (responseBody != null) {
                // 注意：这里读取后，连接会被自动回收进连接池
                return responseBody.string();
            }
            return "";
        }
    }

    /**
     * 判断该 HTTP Method 是否允许携带请求体
     */
    private boolean requiresRequestBody(String method) {
        return "POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method);
    }

    /**
     * 过滤 Hop-by-hop headers，防止透传给下游导致协议错误
     */
    private boolean isSafeHeader(String headerName) {
        String lowerName = headerName.toLowerCase();
        return !"host".equals(lowerName)
                && !"content-length".equals(lowerName)
                && !"connection".equals(lowerName)
                && !"transfer-encoding".equals(lowerName);
    }
}