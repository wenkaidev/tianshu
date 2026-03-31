package com.tianshu.router;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 天枢系统路由模块启动类
 * @author tianshu
 */
@EnableScheduling
@SpringBootApplication(exclude = {
    org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration.class,
    org.mybatis.spring.boot.autoconfigure.MybatisAutoConfiguration.class
})
public class TianshuRouterApplication {

    public static void main(String[] args) {
        SpringApplication.run(TianshuRouterApplication.class, args);
        System.out.println("========================================");
        System.out.println("    天枢路由服务启动成功！");
        System.out.println("========================================");
    }
}
