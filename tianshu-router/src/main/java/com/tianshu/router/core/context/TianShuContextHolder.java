package com.tianshu.router.core.context;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 基于 ThreadLocal 的上下文静态持有者
 */
public class TianShuContextHolder {
    
    private static final Logger log = LoggerFactory.getLogger(TianShuContextHolder.class);
    
    /**
     * ThreadLocal 变量，存储当前线程的天枢上下文
     */
    private static final ThreadLocal<TianShuContext> CONTEXT_HOLDER = new ThreadLocal<>();
    
    /**
     * 设置当前线程的上下文
     *
     * @param context 天枢上下文对象
     */
    public static void setContext(TianShuContext context) {
        if (context == null) {
            log.warn("尝试设置 null 上下文到 ThreadLocal");
        }
        CONTEXT_HOLDER.set(context);
    }
    
    /**
     * 获取当前线程的上下文
     * 可在任意业务逻辑中调用
     * 
     * @return 天枢上下文对象，如果不存在则返回 null
     */
    public static TianShuContext getContext() {
        return CONTEXT_HOLDER.get();
    }
    
    /**
     * 获取当前线程的上下文（带空检查）
     * 
     * @return 天枢上下文对象
     * @throws IllegalStateException 如果上下文不存在
     */
    public static TianShuContext getContextRequired() {
        TianShuContext context = CONTEXT_HOLDER.get();
        if (context == null) {
            throw new IllegalStateException("当前线程未绑定TianShuContext，请在过滤器初始化时设置");
        }
        return context;
    }
    
    /**
     * 清除当前线程的上下文
     * 必须在请求结束时调用，防止内存泄漏
     * 
     * 注意：在 Filter 的 finally 块中调用此方法
     */
    public static void clearContext() {
        CONTEXT_HOLDER.remove();
    }
    
    /**
     * 检查当前线程是否存在上下文
     * 
     * @return true-存在上下文，false-不存在
     */
    public static boolean hasContext() {
        return CONTEXT_HOLDER.get() != null;
    }
    
    /**
     * 获取 TraceID（方便日志打印）
     * 
     * @return TraceID，如果不存在则返回 "N/A"
     */
    public static String getTraceId() {
        TianShuContext context = CONTEXT_HOLDER.get();
        return context != null ? context.getTraceId() : "N/A";
    }
}
