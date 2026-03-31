package com.tianshu.common.utils;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 真实客户端 IP 提取器
 * 适配各种反向代理场景
 */
public class IpUtils {
    
    private static final String[] IP_HEADER_CANDIDATES = {
        "X-Forwarded-For",
        "Proxy-Client-IP",
        "WL-Proxy-Client-IP",
        "HTTP_CLIENT_IP",
        "HTTP_X_FORWARDED_FOR",
        "X-Real-IP"
    };
    
    /**
     * 从请求中提取真实客户端 IP
     */
    public static String getClientIp(HttpServletRequest request) {
        for (String header : IP_HEADER_CANDIDATES) {
            String ipList = request.getHeader(header);
            if (ipList != null && !ipList.isEmpty() && !"unknown".equalsIgnoreCase(ipList)) {
                // X-Forwarded-For 可能包含多个 IP，取第一个
                return ipList.split(",")[0].trim();
            }
        }
        
        String remoteAddr = request.getRemoteAddr();
        return "0:0:0:0:0:0:0:1".equals(remoteAddr) ? "127.0.0.1" : remoteAddr;
    }
    
    /**
     * 验证 IP 是否合法
     */
    public static boolean isValidIp(String ip) {
        if (ip == null || ip.isEmpty()) {
            return false;
        }
        return ip.matches("^((25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)\\.){3}" +
                         "(25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)$");
    }
}
