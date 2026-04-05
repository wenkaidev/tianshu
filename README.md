# TianShu API Gateway (天枢网关)

**"天枢 (Dubhe)"**，北斗七星之首，司北半球星空之导航。

天枢网关是一款基于全异步非阻塞架构打造的金融级、多协议、高可扩展的动态 API 网关。旨在为微服务架构提供极简的路由编排、动态脚本清洗与秒级可观测性能力。

[English Documentation](#) | [中文文档](#)

---

## 🚀 核心特性 (Key Features)

### ⚡ 极致性能 (High Performance)
基于全异步责任链模型，内置 Redis Pipeline 毫秒级时间分片聚合打点，单节点轻松支撑数万并发（QPS 30k+）。

### 🌐 多协议适配 (Multi-Protocol)
原生支持 HTTP/HTTPS，无缝对接 Spring Cloud (Nacos) 微服务，并深度支持原生 TCP (Socket) 报文透传与解析。

### 🔧 动态沙箱引擎 (Dynamic Sandbox Engine)
内置极度安全的 Groovy AST 抽象语法树沙箱。支持热插拔的 Pre/Post 拦截脚本，无需发版即可实现复杂的鉴权、验签、脱敏与报文篡改。

### 🎯 千面路由与编排 (Dynamic Routing & Orchestration)
- 支持基于报文内容的动态条件路由（不仅仅是 Path 路由）
- 内置 XmlMapConverter，自动抹平 XML/JSON 报文差异，统一降维为 Map 处理
- 支持基于 FreeMarker 的响应模板引擎，按需组装最终返回报文

### 🛡️ 金融级高可用 (Resilience)
支持逻辑层与物理层双重 Mock (挡板)、一键防重放 (Idempotency)、动态重试机制及全息调用链路日志追踪。

### 📊 极客视界大盘 (Real-time Dashboard)
无需额外部署 Prometheus/ClickHouse，仅依赖 Redis 即可实现毫秒级延迟大盘，涵盖实时 QPS、P99耗时、全局成功率及动态红黑榜。

---

## 🏗️ 架构概览 (Architecture)

天枢网关的核心流转基于**「职责分离的异步责任链 (Async Filter Chain)」**模型：

1. **Pre Filters (前置拦截层)**：全局日志初始化 → 报文探针脱壳 (Payload Parse) → 幂等防重 → 逻辑接口匹配 → 前置沙箱脚本 (加签/改参)

2. **Route & Mock (路由与挡板层)**：执行 Groovy 路由脚本，进行短路匹配；判断是否命中物理层 Mock 挡板以保护下游

3. **Invoker (网络外呼层)**：基于动态配置发起 HTTP (OkHttp 异步池) / Nacos 服务发现 / TCP 长连接透传

4. **Post Filters (后置清洗层)**：异构报文解包 → 后置沙箱脚本 (脱敏/数据提取)

5. **Render (视图渲染层)**：基于 FreeMarker 模板，将清洗后的扁平数据渲染为定制化 JSON 响应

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
mysql -u root -p tianshu < script/tianshu_schema_data.sql
```

### 3. 修改配置

修改 `tianshu-admin/src/main/resources/application.yml` 中的数据源与 Redis 配置：

```yaml
spring:
  datasource:
    url: jdbc:mysql://36.151.148.182:3306/tianshu?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai
    username: root
    password: your_password
  data:
    redis:
      host: 36.151.148.182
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
curl -X POST http://127.0.0.1:8080/api/v1/pay/create \
  -H "Content-Type: application/json" \
  -d '{"pay_channel": "WXPAY", "order_id": "TS2026040401", "amount": 998}'
```

### 2. 网关内部发生的魔法

- **路由**：提取 pay_channel，动态匹配到微信物理通道
- **前置脚本**：Groovy 动态生成防篡改 MD5 签名并塞入上下文
- **请求模板**：将 JSON 转换为下游需要的臃肿 XML 报文
- **后置脚本**：将下游返回的 XML 解析为 Map，并剥离脏数据
- **响应模板**：将纯净的 `${prepay_id!}` 组装为优美的 JSON 返回

### 3. 最终收到响应

```json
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
- Java 17
- Spring Boot 3.2.0
- MyBatis
- Redis (Lettuce)
- MySQL 8.X
- Groovy (AST Sandboxed)
- FreeMarker
- OkHttp (Async)

### 前端
- Vue 3
- Vite 5.0
- Element Plus
- Axios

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
- [x] Redis 极速时序实时监控大盘
- [ ] 接入 Sentinel 实现动态限流与熔断降级
- [ ] 丰富管理后台 UI，实现拖拽式路由编排与全息日志审计
- [ ] 支持 gRPC 协议
- [ ] 分布式链路追踪集成 (SkyWalking/Jaeger)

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

## 📄 License

© 2026 wenkaidev. All rights reserved.

---

**天枢网关** - 让 API 路由更简单、更强大、更可靠 ⭐
