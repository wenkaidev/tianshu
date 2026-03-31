# 天枢系统 (TianShuHub System)

## 项目结构

```
tianshu/
├── tianshu-admin/     # Spring Boot 后端管理模块
├── tianshu-common/    # 公共模块
└── tianshu-ui/            # Vue 3 前端界面
```

## 技术栈

### 后端
- Java 17
- Spring Boot 3.2.0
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

进入 admin 模块并启动：

```bash
cd tianshu-admin
mvn spring-boot:run
```

或者直接运行 `TianshuAdminApplication` 类。

后端服务将在 http://localhost:8080 启动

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

### tianshu-common
- 公共工具类
- 通用常量定义
- 基础数据结构

### tianshu-ui
- Vue 3 单页面应用
- Element Plus UI 组件库
- 响应式设计

## 开发环境要求

- JDK 17+
- Node.js 18+
- Maven 3.6+

## 测试页面功能

前端测试页面包含以下功能：
- ✅ 按钮交互测试
- ✅ 表单提交测试
- ✅ 表格展示测试
- ✅ 对话框测试
- ✅ 加载状态测试

## 注意事项

1. 确保前后端端口没有被占用
   - 后端：8080
   - 前端：3000

2. 前端通过代理配置访问后端 API
   - 代理路径：/api -> http://localhost:8080

3. 首次启动前需要安装依赖
   ```bash
   # 后端
   mvn clean install
   
   # 前端
   npm install
   ```
