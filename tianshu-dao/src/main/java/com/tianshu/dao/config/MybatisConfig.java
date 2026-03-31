package com.tianshu.dao.config;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis 配置类
 * 
 * @author tianshu
 */
@Configuration
@MapperScan(basePackages = "com.tianshu.dao.mapper", annotationClass = Mapper.class)
public class MybatisConfig {

    // MyBatis 配置将通过 application.yml 进行
    // 包括：mapUnderscoreToCamelCase、typeAliasesPackage 等
}
