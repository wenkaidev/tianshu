# TianShu (外部系统集成中枢)

> **天枢（TianShu）——北斗七星之首，司北半球星空之导航。**

<div align="center">

[![Gitee](https://img.shields.io/badge/Gitee-仓库-c71d23?logo=gitee)](https://gitee.com/nt_zhaowenkai/tianshu)
[![GitHub](https://img.shields.io/badge/GitHub-仓库-181717?logo=github)](https://github.com/wenkaidev/tianshu)
[![License](https://img.shields.io/badge/License-Proprietary-blue.svg)](#-license)

</div>

天枢是一款**企业级 API 出口网关与三方对接中间件**，专注于解决系统集成、服务解耦与三方对接复杂度问题。作为统一的外部调用出入口，天枢收敛所有第三方服务接口，通过逻辑接口抽象层彻底解耦业务系统与物理实现，提供熔断降级、动态路由、报文转换等核心能力。

---

## 🎯 核心价值

### 🔌 统一出口网关
所有对外部系统的调用统一收口，集中管理认证、限流、监控等横切关注点，终结"烟囱式"外部对接。

### 🛡️ 故障隔离保护
基于 Sentinel 的物理接口级精准熔断、超时控制、降级策略，防止第三方故障雪崩影响核心业务。

### 🔄 灵活编排适配
Groovy 脚本动态处理报文转换、字段映射、业务校验，无需修改代码即可适配新接口。

---

## 📦 项目结构

```
tianshu/
├── tianshu-admin/         # Spring Boot 后端管理模块（配置管理、接口编排）
├── tianshu-common/        # 公共模块（通用工具、常量、数据模型）
├── tianshu-dao/           # 数据访问层（Entity、Mapper、MyBatis 配置）
├── tianshu-router/        # API 网关路由模块（请求转发、策略执行）
└── tianshu-ui/            # Vue 3 前端界面
```

---

## 🌐 在线演示 (Live Demo)

您可以通过以下地址在线体验天枢网关系统：

- **演示地址**: http://www.tianshudev.cn
- **用户名**: `tianshu`
- **密码**: `tianshu`

> ⚠️ **注意**: 演示环境为公共测试环境，请勿存储敏感数据。数据可能会定期清理。

---

## 🚀 快速开始 (Quick Start)

### 1. 环境准备

- JDK 17+
- Maven 3.6+
- Node.js 18+
- MySQL 8.X
- Redis 5.0+

### 2. 初始化数据库

执行项目中提供的 SQL 脚本初始化天枢的规则数据库：

```bash
mysql -u root -p tianshu < sql/init.sql
```

### 3. 修改配置

修改 `tianshu-admin/src/main/resources/application.yml` 中的数据源与 Redis 配置：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/tianshu?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai
    username: root
    password: your_password
  data:
    redis:
      host: localhost
      port: 6379
      password: your_redis_password
```

### 4. 编译后端项目

在项目根目录执行：

```bash
mvn clean install
```

### 5. 启动后端服务

**启动 Admin 管理模块：**

```bash
cd tianshu-admin
mvn spring-boot:run
```

Admin 服务将在 http://localhost:8080 启动

**启动 Router 网关模块：**

```bash
cd tianshu-router
mvn spring-boot:run
```

Router 服务将在 http://localhost:8081 启动

> **注意：** Router 模块需要 Redis 服务支持，请确保 Redis 已启动

### 6. 启动前端服务

```bash
cd tianshu-ui
npm install
npm run dev
```

前端服务将在 http://localhost:3000 启动

---

## 💡 极简使用示例 (Usage Example)

体验天枢网关强大的**"一转多动态路由"与"报文篡改"**能力：

### 1. 发起请求 (模拟前端发起统一创单)

```bash
curl -X POST http://127.0.0.1:8081/api/v1/pay/create \
  -H "Content-Type: application/json" \
  -H "X-B3-TraceId: uubopi3i" \
  -H "X-Request-Id: um33764f" \
  -H "X-Api-Code: LOGICAL_PAY_CREATE" \
  -d '{"pay_channel": "WXPAY", "order_id": "TS2026040401", "amount": 998}'
```

**关键请求头说明：**

| Header | 值 | 作用 |
|--------|-----|------|
| `X-B3-TraceId` | `uubopi3i` | **链路追踪 ID**：用于全链路日志关联，支持从上游系统透传或网关自动生成 |
| `X-Request-Id` | `um33764f` | **幂等校验 ID**：强制要求，基于 Redis SETNX 实现 5 分钟窗口期防重放保护 |
| `X-Api-Code` | `LOGICAL_PAY_CREATE` | **逻辑接口编码**：网关根据此编码 O(1) 查询本地缓存，匹配对应的物理接口与路由规则 |

> **注意：** 网关服务运行在 `8081` 端口（Router 模块），而非 Admin 管理端的 `8080` 端口

### 2. 网关内部发生的魔法

- **路由匹配**：提取 `X-Api-Code`，从 JVM 本地缓存 O(1) 查询配置，执行 Groovy 脚本动态匹配到微信物理通道
- **幂等校验**：基于 `X-Request-Id` 进行 Redis SETNX 原子操作，拦截重复提交请求
- **前置脚本**：Groovy 沙箱动态生成防篡改 MD5 签名并塞入 BusinessData 上下文
- **请求渲染**：基于 FreeMarker 模板将内部 JSON 转换为下游需要的臃肿 XML 报文
- **网络外呼**：通过 OkHttp 连接池发起真实 HTTP 请求，Sentinel 熔断保护实时监测
- **后置脚本**：将下游返回的 XML 解析为 Map，执行脱敏、数据提取等清洗逻辑
- **响应渲染**：基于 FreeMarker 模板将纯净的 `${prepay_id!}` 组装为优美的 JSON 返回
- **异步日志**：全息日志非阻塞投递至 ArrayBlockingQueue，定时批量写入 MySQL
- **监控打点**：LongAdder 内存蓄水池累加 QPS/耗时指标，每 3 秒通过 Redis Pipeline 刷盘

### 3. 最终收到响应

```
{
  "gateway_code": 200,
  "msg": "微信创单成功",
  "trade_data": {
    "channel": "WeChat",
    "prepay_id": "wx201410272009395522657a690389285100"
  }
}
```

---

## 💡 解决什么问题

### 🏗️ 终结“烟囱式”外部对接
**痛点：** 各业务线散落大量直连第三方的代码，重复造轮子，资产无法全局盘点  
**解决：** 作为企业级统一出入口，收敛所有第三方服务调用，实现外部接口的资产化、集中式管理

### 🔗 打破内外网契约的强耦合
**痛点：** 下游外部接口一旦变更字段或 URL，内部所有调用方必须集体改代码发版  
**解决：** 通过“逻辑接口”作为稳定的防腐层（ACL），外部物理接口的任何变动都被网关在底层消化，内部业务系统实现“零感知”

### 🌐 抹平多协议与异构报文壁垒
**痛点：** 外部系统协议繁杂（HTTP/TCP/SpringCloud），报文千奇百怪（XML/JSON/竖线分隔）  
**解决：** 内置智能探针与转换引擎，结合 FreeMarker 响应模板，将所有异构报文“降维”统一为标准 JSON 内部模型

### ❄️ 阻断外部故障引发的“雪崩效应”
**痛点：** 某单一第三方通道宕机，导致网关线程池被打满，拖垮其他正常业务线  
**解决：** 引入基于 Sentinel 的物理接口级精准熔断与隔离，辅以动态重试与双层 Mock 机制，即使下游全挂也能优雅降级

### ⚡ 化解突发洪峰导致的系统瘫痪
**痛点：** 大促秒杀等瞬时高并发场景下，同步等待外部慢接口会导致系统连接数耗尽而 OOM  
**解决：** 支持业务级纯异步分发 (Fire-and-Forget)，网关毫秒级响应受理成功，后台独立线程池异步排队执行，实现极致的“削峰填谷”

### 🔄 消除复杂业务的硬编码路由
**痛点：** 诸如“大额走专线，小额走普通通道”的业务路由逻辑硬编码在业务系统中，难以维护  
**解决：** 提供基于报文内容的动态路由与编排引擎，通过 Groovy 脚本实时解析请求参数，实现智能动态分发

### 🚀 摆脱规则变更对系统发版的依赖
**痛点：** 修改一个路由条件、新增一个拦截规则，都需要走漫长的代码发布流程  
**解决：** 全面对接 Nacos 配置中心，无论是添加前置加签策略、后置清洗脚本，还是调整熔断阈值，均支持运行时热更新、即刻生效

### 🛡️ 解决数据越权与隐私泄露风险
**痛点：** 外部系统返回的敏感数据（如明文手机号、密码等）直接穿透到内部，存在极大的安全合规风险  
**解决：** 内置极度安全的 Groovy AST 双向沙箱，利用前置策略完成统一加签/验签，利用后置策略在网关层完成敏感数据的强制抹除与脱敏

### 🔍 破局跨系统调用的“黑盒调试”困境
**痛点：** 跨系统出问题时，内部与第三方互相扯皮，由于报文流失导致死无对证  
**解决：** 全局注入 TraceId，提供全息调用快照追踪，完整记录请求原始报文、网关清洗快照、物理层真实往返报文，一键定位故障根因

---

## 🚀 技术亮点

### 🏛️ 标准 Spring Cloud 微服务架构
基于 Spring Boot 3.2 + Spring Cloud 构建，天然支持 Nacos 服务发现与配置中心，可快速集成到现有微服务体系，零学习成本部署。

### ⛓️ 责任链模式 + 异步线程池
基于 Filter Chain 设计，通过自定义 ThreadPoolTaskExecutor 线程池处理请求，配合 ContextAwareSupplier 解决 ThreadLocal 跨线程传递问题。

### 💾 JVM 本地缓存 + Redis Pub/Sub 热更新
ConcurrentHashMap 存储配置实现 O(1) 极速查询，通过 Redis 消息监听器实现秒级配置热刷新，无需重启服务。

### 🔥 Sentinel 熔断降级
集成 Alibaba Sentinel，支持物理接口级别的异常比例/响应时间熔断，防止第三方故障雪崩影响核心业务。

### 🎭 模板方法 + 策略模式
AbstractProtocolInvoker 统一处理超时、日志、异常翻译，Http/OpenFeign/Custom 等协议执行器按需扩展，支持 TCP Socket 透传与 Spring Cloud Nacos 微服务调用。

### 🛡️ Groovy AST 安全沙箱
白名单机制限制脚本可访问的类与方法，Pre/Post 拦截器动态处理鉴权、验签、报文转换，避免硬编码。

### 📝 异步日志批量入库
ArrayBlockingQueue (10000容量) + @Scheduled 定时任务，每 1 秒 drainTo 批量抽取 500 条日志写入 MySQL。

### 📊 Redis Pipeline 监控聚合
LongAdder 内存蓄水池规避 CAS 冲突，每 3 秒通过 executePipelined 将数百次网络 I/O 压缩为 1 次，HINCRBY 原子累加 QPS/成功率/耗时指标，TTL 自动过期。

### 🌐 OkHttp 连接池复用
全局 ConnectionPool (200 空闲连接, 5 分钟保活)，动态接口级超时覆盖，禁用重定向保障幂等性。

### 🎯 双重 Mock 挡板机制
逻辑层 Mock (Order 20) 快速返回测试数据中断责任链，物理层 Mock (Order 50) 模拟下游响应继续执行后置过滤器。

---

## 🏗️ 架构概览

天枢网关的核心流转基于**「职责分离的异步责任链 (Async Filter Chain)」**模型，共分为 **14 个标准过滤器节点**：

```
请求进入 → Pre Filters (8个) → Route & Mock (3个) → Post Filters (3个) → 响应返回
```

### 一、Pre Filters (前置拦截层)

#### 1. GlobalLogInitFilter (Order: -100)
- 生成全局链路追踪 TraceId (支持从 Header 提取或自动生成)
- 记录请求起始时间，植入 SLF4J MDC
- **绝对首发节点**，为全链路日志奠定基础

#### 2. LogicalRouteMatchFilter (Order: 10)
- 从 Header 提取 `X-Api-Code`，O(1) 查询 JVM 本地缓存
- 执行 Groovy 路由脚本，动态匹配物理接口
- 挂载完整的 LogicalApiConfig、RouteMappingConfig、PhysicalApiConfig 到上下文

#### 3. IdempotencyFilter (Order: 15)
- 强制校验 `X-Request-Id` Header
- 基于 Redis SETNX 实现分布式幂等防重放 (5分钟窗口期)
- 重复请求直接拦截，保护下游业务系统

#### 4. LogicalMockFilter (Order: 20)
- 检查逻辑接口是否开启 Mock 挡板
- 命中则直接返回 Mock 报文并中断责任链
- 用于快速测试与开发环境隔离

#### 5. PayloadParseFilter (Order: 28)
- 智能探测请求报文格式 (JSON/XML/纯文本)
- 统一降维解析为 `Map<String, Object>` 存入 BusinessData
- 抹平异构报文差异，为后续脚本处理提供统一数据模型

#### 6. PreStrategyFilter (Order: 30)
- 遍历执行前置 Groovy 策略脚本
- 通过引用传递直接修改 BusinessData 内存
- 实现鉴权、验签、加签、字段篡改等业务逻辑

#### 7. RequestRenderFilter (Order: 40)
- 基于 FreeMarker 模板渲染物理层请求报文
- 将内部扁平化数据转换为下游所需的臃肿 XML/JSON 格式
- 支持动态字段映射与报文组装

#### 8. RedisCachePreFilter (Order: 45)
- 查询 Redis 缓存，命中则直接短路返回
- 减轻下游压力，提升响应速度

---

### 二、Route & Invoker (路由与外呼层)

#### 9. PhysicalMockFilter (Order: 50)
- 检查物理接口是否开启 Mock 挡板
- 模拟下游真实响应，但**不中断责任链**
- 继续执行后置过滤器，完整验证业务流程

#### 10. PhysicalCircuitBreakerFilter (Order: 90)
- 集成 Alibaba Sentinel，申请熔断令牌
- 支持异常比例/响应时间熔断规则
- 触发熔断时伪造 503 响应，防止雪崩效应

#### 11. ProtocolRouteFilter (Order: 100)
- **前置与后置阶段的分水岭**
- 根据协议类型 (HTTP/OpenFeign/Custom/TCP) 动态选取 Invoker
- 发起真实网络请求，记录纯 I/O 耗时
- 精准捕获 ConnectException/SocketTimeoutException 等网络异常

---

### 三、Post Filters (后置清洗层)

#### 12. PostStrategyFilter (Order: 110)
- 智能探测下游响应报文格式 (JSON/XML/纯文本)
- 统一降维解析为 Map，暴露给 Groovy 沙箱
- 执行后置策略脚本：脱敏、数据提取、敏感字段抹除
- 将清洗后的数据存入 SystemExtMap，供渲染层使用

#### 13. ResponseRenderFilter (Order: 120)
- **责任链最后一环**
- 基于 FreeMarker 模板引擎渲染最终响应报文
- 将清洗后的数据组装为定制化 JSON 返回
- 未配置模板时智能兜底透传原始报文

#### 14. RedisCachePostFilter (Order: 130)
- 将响应结果写入 Redis 缓存
- 设置 TTL，加速后续相同请求

---

## 📊 性能基准测试 (Benchmark)

在 8 核 16G 的标准服务器上，利用 wrk 工具进行极限压测（消除网络 IO 损耗，测试纯粹的网关引擎转发能力）：

| 测试场景 | QPS |
|---------|-----|
| 空跑路由测试 (Mock开启) | ~ 35,000 |
| HTTP 透明代理 (Echo Server) | ~ 15,000 |
| 高复杂度 Groovy 脚本 (含加解密) | ~ 8,000 |

> **附录**：即使在万级并发下，天枢网关基于 Redis Pipeline 的监控埋点对系统耗时的影响不足 2ms

---

## 🛠️ 技术栈

### 后端
- **Java 17** - LTS 长期支持版本
- **Spring Boot 3.2.0** - 现代微服务框架
- **Spring Cloud Commons** - 微服务通用组件
- **Spring Cloud LoadBalancer** - 负载均衡器
- **Alibaba Nacos Client 2.3.0** - 服务发现与配置中心
- **Alibaba Sentinel 1.8.6** - 熔断降级与限流
- **MyBatis** - ORM 持久层框架
- **Redisson 3.32.0** - Redis 客户端
- **Groovy 4.0.15** - 动态脚本引擎 (AST Sandboxed)
- **FreeMarker 2.3.32** - 模板引擎
- **OkHttp 4.12.0** - HTTP 客户端 (连接池复用)
- **FastJSON 1.2.83** - JSON 解析
- **MySQL 8.X** - 关系型数据库

### 前端
- **Vue 3** - 渐进式 JavaScript 框架
- **Vite 5.0** - 下一代前端构建工具
- **Element Plus** - Vue 3 UI 组件库
- **Axios** - HTTP 客户端

---

## 📝 模块说明

### tianshu-admin
- Spring Boot 应用主模块
- 提供 REST API 接口
- 包含业务逻辑处理
- 配置管理功能（逻辑接口、物理接口、策略模板）
- 接口编排功能
- 实时监控大盘

### tianshu-dao
- 数据访问层
- Entity 实体类
- MyBatis Mapper 接口和 XML
- 数据源配置

### tianshu-router
- API 网关核心模块
- 请求路由转发
- Groovy 策略脚本执行
- 配置缓存管理（全量加载 + 增量更新）
- 异步责任链引擎
- 日志记录

### tianshu-common
- 公共工具类
- 通用常量定义
- 基础数据结构（Result、Model 等）
- Redis 键常量定义
- Groovy 沙箱工具

### tianshu-ui
- Vue 3 单页面应用
- Element Plus UI 组件库
- 响应式设计
- 实时监控可视化

---

## 🗺️ 演进路线图 (Roadmap)

- [x] 基于异步责任链的核心引擎
- [x] Groovy 动态脚本沙箱与 AST 白名单
- [x] 多协议路由与 Mock 挡板
- [x] FreeMarker 响应报文渲染
- [x] Redis Pipeline 极速时序实时监控大盘
- [x] Alibaba Sentinel 物理接口级熔断降级
- [x] 标准 Spring Cloud 微服务架构集成
- [ ] 丰富管理后台 UI，实现拖拽式路由编排与全息日志审计
- [ ] 支持 gRPC 协议
- [ ] 分布式链路追踪集成 (SkyWalking/Jaeger)
- [ ] API 文档自动生成 (Swagger/OpenAPI)

---

## ⚠️ 注意事项

1. **端口配置**：确保各服务端口没有被占用
   - Admin 后端：8080
   - Router 网关：8081
   - 前端：3000
   - Redis：6379

2. **代理配置**：前端通过代理配置访问后端 API
   - 代理路径：/api -> http://localhost:8080

3. **首次启动**：需要先安装依赖
   ```bash
   # 后端
   mvn clean install
   
   # 前端
   npm install
   ```

4. **Router 模块依赖**
   - MySQL 数据库连接
   - Redis 缓存服务

5. **数据库配置**
   - 在 `tianshu-admin/src/main/resources/application.yml` 中配置数据库连接
   - 在 `tianshu-admin/src/main/resources/application.yml` 中配置 Redis 连接

---

## 🤝 参与贡献 (Contributing)

我们非常欢迎任何形式的贡献！

如果您发现了 Bug 或有新功能建议，请提交 Issue。

如果您想提交代码，请遵循以下流程：

1. Fork 本仓库
2. 创建您的 Feature 分支 (`git checkout -b feature/AmazingFeature`)
3. 提交您的更改 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 开启一个 Pull Request

---

## 📧 联系我 (Contact)

如有技术问题或合作意向，欢迎通过以下方式联系：

- **Email**: [1142937546@qq.com](mailto:your-email@example.com)
- **GitHub Issues**: [提交问题](https://github.com/wenkaidev/tianshu/issues)

我将在 24 小时内回复您的问题。

---

## 📄 License

© 2026 wenkaidev. All rights reserved.

---

**天枢网关** - 北斗七星之首，司北半球星空之导航 ⭐

让 API 路由更简单、更强大、更可靠！
