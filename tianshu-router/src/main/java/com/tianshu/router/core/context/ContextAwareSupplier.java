package com.tianshu.router.core.context;

import java.util.function.Supplier;

/**
 * 异步上下文防丢失包装器
 * 
 * 核心原理：
 * 1. 在 Tomcat 主线程 new 这个对象时，提前把当前线程的 Context 截留下来！
 * 2. 在异步线程执行时，将截留的 Context 强行植入当前异步线程的 ThreadLocal 中
 * 3. 异步线程执行完毕，必须清空 ThreadLocal，防止线程池复用导致的脏数据污染
 * 
 * @param <T> Supplier 返回类型
 */
public class ContextAwareSupplier<T> implements Supplier<T> {

    /**
     * 在主线程构造时捕获的上下文
     * 这是从 ThreadLocal 中截取下来的快照
     */
    private final TianShuContext capturedContext;
    
    /**
     * 被包装的原始 Supplier
     */
    private final Supplier<T> delegate;

    /**
     * 构造函数
     * 
     * @param delegate 需要被包装的 Supplier（通常是责任链调度逻辑）
     */
    public ContextAwareSupplier(Supplier<T> delegate) {
        // 1. 在 Tomcat 主线程 new 这个对象时，提前把当前线程的 Context 截留下来！
        this.capturedContext = TianShuContextHolder.getContext();
        this.delegate = delegate;
    }

    /**
     * 异步线程执行入口
     * 
     * @return 责任链执行结果
     */
    @Override
    public T get() {
        // 以下代码在网关专属的 tianshuAsyncExecutor 异步线程中执行！
        
        // 2. 将截留的 Context 强行植入当前异步线程的 ThreadLocal 中
        TianShuContextHolder.setContext(capturedContext);
        try {
            // 3. 执行真正的责任链调度逻辑
            return delegate.get();
        } finally {
            // 4. 极其重要：异步线程执行完毕，必须清空 ThreadLocal！
            // 否则由于线程池复用，下一次别的请求拿到这个线程，会读到上一个请求的脏数据。
            TianShuContextHolder.clearContext();
        }
    }
}
