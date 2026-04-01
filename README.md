# 天枢系统 (TianShuHub System)

## 项目结构

```
tianshu/
├── tianshu-admin/         # Spring Boot 后端管理模块（配置管理、接口编排）
├── tianshu-common/        # 公共模块（通用工具、常量、数据模型）
├── tianshu-dao/           # 数据访问层（Entity、Mapper、MyBatis 配置）
├── tianshu-router/        # API 网关路由模块（请求转发、策略执行）
└── tianshu-ui/            # Vue 3 前端界面
```

## 技术栈

### 后端
- Java 17
- Spring Boot 3.2.0
- MyBatis
- Redis (Redisson)
- MySQL 8.X
- Maven

### 前端
- Vue 3
- Vite 5.0
- Element Plus
- Axios

## 快速开始

### 1. 编译后端项目

在项目根目录执行：

```bash
mvn clean install
```

### 2. 启动后端服务

**启动 Admin 管理模块：**

```bash
cd tianshu-admin
mvn spring-boot:run
```

或者直接运行 `TianshuAdminApplication` 类。

Admin 服务将在 http://localhost:8080 启动

**启动 Router 网关模块：**

```bash
cd tianshu-router
mvn spring-boot:run
```

或者直接运行 `TianshuRouterApplication` 类。

Router 服务将在 http://localhost:8081 启动

> **注意：** Router 模块需要 Redis 服务支持，请确保 Redis 已启动（默认端口 6379）

### 3. 启动前端服务

进入 ui 模块：

```bash
cd tianshu-ui
npm install
npm run dev
```

前端服务将在 http://localhost:3000 启动

## 模块说明

### tianshu-admin
- Spring Boot 应用主模块
- 提供 REST API 接口
- 包含业务逻辑处理
- 配置管理功能（逻辑接口、物理接口、策略模板）
- 接口编排功能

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
- 日志记录

### tianshu-common
- 公共工具类
- 通用常量定义
- 基础数据结构（Result、Model 等）
- Redis 键常量定义

### tianshu-ui
- Vue 3 单页面应用
- Element Plus UI 组件库
- 响应式设计

## 开发环境要求

- JDK 17+
- Node.js 18+
- Maven 3.6+
- MySQL 8.X
- Redis

## 测试页面功能

前端测试页面包含以下功能：
- ✅ 按钮交互测试
- ✅ 表单提交测试
- ✅ 表格展示测试
- ✅ 对话框测试
- ✅ 加载状态测试

## 注意事项

1. 确保各服务端口没有被占用
   - Admin 后端：8080
   - Router 网关：8081
   - 前端：3000
   - Redis：6379

2. 前端通过代理配置访问后端 API
   - 代理路径：/api -> http://localhost:8080

3. 首次启动前需要安装依赖
   ```bash
   # 后端
   mvn clean install
   
   # 前端
   npm install
   ```

4. Router 模块依赖
   - MySQL 数据库连接
   - Redis 缓存服务

5. 数据库配置
   - 在 `tianshu-router/src/main/resources/application.yml` 中配置数据库连接
   - 在 `tianshu-router/src/main/resources/application.yml` 中配置 Redis 连接
