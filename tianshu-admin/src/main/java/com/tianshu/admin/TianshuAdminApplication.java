package com.tianshu.admin;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 天枢系统启动类
 * @author tianshu
 */
@SpringBootApplication
@MapperScan(basePackages = "com.tianshu.dao.mapper")
public class TianshuAdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(TianshuAdminApplication.class, args);
        System.out.println("========================================");
        System.out.println("    天枢系统启动成功！");
        System.out.println("========================================");
    }
}
