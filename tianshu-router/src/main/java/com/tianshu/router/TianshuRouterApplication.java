package com.tianshu.router;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 天枢系统路由模块启动类
 * @author tianshu
 */
@EnableScheduling
@SpringBootApplication  // 不再排除 DataSource 和 MyBatis 配置，支持直接查库
@MapperScan(basePackages = "com.tianshu.dao.mapper")
public class TianshuRouterApplication {

    public static void main(String[] args) {
        SpringApplication.run(TianshuRouterApplication.class, args);
        System.out.println("========================================");
        System.out.println("    天枢路由服务启动成功！");
        System.out.println("========================================");
    }
}
