-- =============================================
-- 天枢(TianShu)平台数据库初始化脚本
-- 版本: 1.0.0
-- 说明: 创建天枢平台核心业务表
-- =============================================

-- 设置字符集
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- =============================================
-- 1. 项目信息表
-- =============================================
DROP TABLE IF EXISTS `t_tianshu_project`;
CREATE TABLE `t_tianshu_project` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `project_code` varchar(64) NOT NULL COMMENT '项目编码(全局唯一)',
  `project_name` varchar(128) NOT NULL COMMENT '项目名称',
  `description` varchar(255) DEFAULT NULL COMMENT '项目描述',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '逻辑删除(0-正常, 1-删除)',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_project_code` (`project_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='天枢-项目信息表';

-- =============================================
-- 2. 逻辑接口表
-- =============================================
DROP TABLE IF EXISTS `t_tianshu_logical_api`;
CREATE TABLE `t_tianshu_logical_api` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `project_code` varchar(64) NOT NULL COMMENT '所属项目编码',
  `logical_code` varchar(64) NOT NULL COMMENT '逻辑接口CODE(网关入口标识, 如 /api/v1/order)',
  `api_name` varchar(128) NOT NULL COMMENT '逻辑接口名称',
  `description` varchar(255) DEFAULT NULL COMMENT '接口业务描述',
  
  -- === 网关高级特性 ===
  `is_async` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否异步执行(0-同步等待, 1-异步直接返回接收成功)',
  `is_retry` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否开启重试(0-不重试, 1-开启重试)',
  `max_retry_count` int(11) NOT NULL DEFAULT '0' COMMENT '最大重试次数(开启重试时有效)',
  
  -- === 挡板测试 ===
  `is_mock` tinyint(1) NOT NULL DEFAULT '0' COMMENT '逻辑层Mock开关(0-关闭, 1-开启)',
  `mock_response` text COMMENT '逻辑层Mock响应报文',
  
  -- === 状态与审计 ===
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '状态(0-停用, 1-启用)',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  
  -- 修复：改为联合唯一，彻底实现项目级隔离
  UNIQUE KEY `uk_project_logical_code` (`project_code`, `logical_code`),
  KEY `idx_project_code` (`project_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='天枢-逻辑接口表';

-- =============================================
-- 3. 物理接口表
-- =============================================
DROP TABLE IF EXISTS `t_tianshu_physical_api`;
CREATE TABLE `t_tianshu_physical_api` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `project_code` varchar(64) NOT NULL COMMENT '所属项目编码',
  `physical_code` varchar(64) NOT NULL COMMENT '物理接口CODE(项目内唯一)',
  `api_name` varchar(128) NOT NULL COMMENT '物理接口名称',
  `protocol_type` varchar(32) NOT NULL COMMENT '协议类型(HTTP, TCP, CUSTOM)',
  `request_url` varchar(512) DEFAULT NULL COMMENT '请求地址(HTTP适用, 支持多环境JSON)',
  `http_content_type` varchar(64) DEFAULT NULL COMMENT '请求Content-Type(HTTP适用, 如: application/json, text/xml)',
  `connect_timeout_ms` int NOT NULL DEFAULT '3000' COMMENT '建连超时时间(毫秒)',
  `read_timeout_ms` int NOT NULL DEFAULT '5000' COMMENT '响应读取超时时间(毫秒)',
  `target_ip` varchar(64) DEFAULT NULL COMMENT '目标IP(TCP适用)',
  `target_port` int DEFAULT NULL COMMENT '目标端口(TCP适用)',
  `tcp_charset` varchar(32) DEFAULT 'UTF-8' COMMENT '报文字符集(TCP适用, 如: UTF-8, GBK)',
  `tcp_length_field_length` int DEFAULT NULL COMMENT '长度域字节数(TCP适用, 通常为2或4)',
  `tcp_length_calc_type` varchar(64) DEFAULT NULL COMMENT '长度计算方式/补偿方式(TCP适用, 如: INCLUDE_HEADER, EXCLUDE_HEADER, 或配置具体的补偿字节数)',
  `custom_class_name` varchar(255) DEFAULT NULL COMMENT '自定义调用类全限定名(CUSTOM适用)',
  `request_template` text COMMENT '请求报文模板(包含${}变量配置, 将组装好的报文转成对应协议发送)',
  `is_mock` tinyint(1) NOT NULL DEFAULT '0' COMMENT '物理层Mock开关',
  `mock_response` text COMMENT '物理层Mock响应报文',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `service_name` varchar(128) DEFAULT NULL COMMENT '服务名(SpringCloud适用, 如 user-service)',
  `service_path` varchar(255) DEFAULT NULL COMMENT '服务路径(SpringCloud适用, 如 /api/v1/users)',
  `registry_type` varchar(32) DEFAULT NULL COMMENT '注册中心类型(如 NACOS, ZOOKEEPER, 留空代表使用网关本地)',
  `registry_url` varchar(255) DEFAULT NULL COMMENT '独立注册中心地址(跨集群寻址使用, 如 192.168.1.1:8848)',
  `nacos_namespace` varchar(64) DEFAULT NULL COMMENT 'Nacos命名空间ID(多租户隔离使用)',
  `nacos_group` varchar(64) DEFAULT 'DEFAULT_GROUP' COMMENT 'Nacos服务分组',
  `dubbo_interface` varchar(255) DEFAULT NULL COMMENT 'Dubbo接口全限定名(如 com.tianshu.UserService)',
  `dubbo_method` varchar(64) DEFAULT NULL COMMENT 'Dubbo方法名(如 getUserInfo)',
  `dubbo_version` varchar(32) DEFAULT NULL COMMENT 'Dubbo服务版本(如 1.0.0)',
  `dubbo_group` varchar(64) DEFAULT NULL COMMENT 'Dubbo服务分组',
  `dubbo_param_types` varchar(512) DEFAULT NULL COMMENT 'Dubbo方法参数类型全集(逗号分隔, 如 java.lang.String,java.lang.Integer)',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_project_physical_code` (`project_code`,`physical_code`),
  KEY `idx_project_code` (`project_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='天枢-物理接口表';

-- =============================================
-- 4. 策略与脚本模板表
-- =============================================
DROP TABLE IF EXISTS `t_tianshu_strategy_template`;
CREATE TABLE `t_tianshu_strategy_template` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `project_code` varchar(64) NOT NULL COMMENT '所属项目编码',
  `strategy_code` varchar(64) NOT NULL COMMENT '策略编码',
  `strategy_name` varchar(128) NOT NULL COMMENT '策略名称',
  `strategy_type` varchar(32) NOT NULL COMMENT '策略类型(枚举: PRE-前置处理, POST-后置处理)',
  
  -- === 核心脚本区 ===
  `script_language` varchar(32) NOT NULL DEFAULT 'GROOVY' COMMENT '脚本语言类型(GROOVY, JAVASCRIPT等)',
  `script_content` text NOT NULL COMMENT '脚本正文代码',
  `param_schema_json` json DEFAULT NULL COMMENT '脚本所需参数的Schema定义',
  
  -- === 基础配置与审计 ===
  `description` varchar(255) DEFAULT NULL COMMENT '策略功能描述',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '状态(0-停用, 1-启用)',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  
  -- 修改为联合唯一索引，保证项目间隔离
  UNIQUE KEY `uk_project_strategy_code` (`project_code`, `strategy_code`),
  KEY `idx_strategy_type` (`strategy_type`),
  KEY `idx_project_code` (`project_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='天枢-策略与脚本模板表';

-- =============================================
-- 5. 逻辑与物理接口映射编排表
-- =============================================
DROP TABLE IF EXISTS `t_tianshu_route_mapping`;
CREATE TABLE `t_tianshu_route_mapping` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `project_code` varchar(64) NOT NULL COMMENT '所属项目编码',
  `mapping_code` varchar(64) NOT NULL COMMENT '映射关系唯一标识(如: RULE_WX_VIP)',
  `mapping_name` varchar(128) NOT NULL COMMENT '映射规则名称',
  
  `logical_code` varchar(64) NOT NULL COMMENT '逻辑接口CODE',
  `physical_code` varchar(64) NOT NULL COMMENT '物理接口CODE',
  `priority` int(11) NOT NULL DEFAULT '0' COMMENT '路由匹配优先级(数字越大越优先)',
  
  -- 1. 路由条件
  `route_condition_script` text COMMENT '路由条件脚本(Groovy, 返回Boolean)',
  
  -- 2. 极简编排：合并前置与后置策略链
  `strategy_chain_json` json DEFAULT NULL COMMENT '执行策略链(有序数组, 包含策略CODE、类型PRE/POST及参数)',
  
  -- 3. 面向内部业务的最终响应排版
  `response_template` text COMMENT '逻辑接口响应报文模板(支持 ${} 变量注入)',
  
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '映射启用状态(0-停用, 1-启用)',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  
  UNIQUE KEY `uk_project_mapping_code` (`project_code`, `mapping_code`),
  
  KEY `idx_route_engine_query` (`project_code`, `logical_code`, `status`),
  KEY `idx_physical_code` (`physical_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='天枢-逻辑与物理接口映射编排表';

-- =============================================
-- 6. 交易全息日志表
-- =============================================
DROP TABLE IF EXISTS `t_tianshu_transaction_log`;
CREATE TABLE `t_tianshu_transaction_log` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `project_code` varchar(64) NOT NULL COMMENT '所属项目编码',
  `request_id` varchar(64) NOT NULL COMMENT '网关请求流水号(平台内部唯一生成, 代表一次独立的调用)',
  `trace_id` varchar(64) NOT NULL COMMENT '全局追踪流水号(由外部传入, 串联微服务调用树, 允许重复)',
  `biz_no` varchar(128) DEFAULT NULL COMMENT '业务编号(如订单号)',
  `logical_code` varchar(64) NOT NULL COMMENT '请求的逻辑接口CODE',
  `mapping_code` varchar(64) DEFAULT NULL COMMENT '命中的路由映射CODE',
  `physical_code` varchar(64) DEFAULT NULL COMMENT '实际流转的物理接口CODE',
  
  -- === 溯源追踪 ===
  `client_ip` varchar(64) DEFAULT NULL COMMENT '调用方IP(请求网关的客户端真实IP)',
  `gateway_ip` varchar(64) DEFAULT NULL COMMENT '网关节点IP(处理本次请求的天枢服务器IP)',
  
  -- === 报文与耗时 ===
  `platform_req` longtext COMMENT '平台接收请求报文(入站)',
  `platform_resp` longtext COMMENT '平台返回响应报文(出站)',
  `physical_req` longtext COMMENT '发起物理请求报文(外呼)',
  `physical_resp` longtext COMMENT '接收物理响应报文(外呼返回)',
  `retry_count` int(11) NOT NULL DEFAULT '0' COMMENT '当前重试次数',
  `cost_time` int(11) DEFAULT NULL COMMENT '天枢处理总耗时(毫秒)',
  `physical_cost_time` int(11) DEFAULT NULL COMMENT '下游物理接口耗时(毫秒)',
  
  `status_code` varchar(32) NOT NULL COMMENT '核心状态: SUCCESS, MOCK, TIMEOUT, ROUTE_MISS, ERROR, BLOCKED(触发限流/熔断防护)',
  `error_msg` text COMMENT '异常明细(具体的超时原因、脚本报错堆栈等详细错误信息)',
  
  -- === 基础审计 ===
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '请求到达时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '日志更新时间',
  PRIMARY KEY (`id`),
  
  -- 唯一键约束
  UNIQUE KEY `uk_req_id_retry` (`request_id`, `retry_count`),    
  KEY `idx_project_time` (`project_code`, `create_time`), 
  KEY `idx_project_trace` (`project_code`, `trace_id`),
  KEY `idx_project_biz` (`project_code`, `biz_no`),
  KEY `idx_project_logical` (`project_code`, `logical_code`, `create_time`),
  KEY `idx_status_code` (`status_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='天枢-交易全息日志表';

SET FOREIGN_KEY_CHECKS = 1;

-- =============================================
-- 初始化完成提示
-- =============================================
SELECT '天枢平台数据库表初始化完成！' AS message;
