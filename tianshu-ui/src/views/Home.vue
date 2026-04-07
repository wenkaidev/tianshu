<template>
  <div class="home-container">
    <el-container>
      <!-- 顶部导航栏 -->
      <SystemHeader ref="systemHeaderRef" @project-change="handleProjectChange" />
      
      <el-main>
        <el-card>
          <template #header>
            <div class="card-header">
              <span>欢迎使用天枢系统</span>
            </div>
          </template>
          <div class="welcome-content">
            <h2>欢迎访问天枢 API 网关中台</h2>
            <p>请点击下方功能按钮或从左侧导航栏选择功能模块</p>
            
            <el-divider></el-divider>
            
            <h3>快捷入口</h3>
            <el-row :gutter="20" style="margin-top: 20px;">
              <el-col :span="6">
                <el-card shadow="hover" class="feature-card" @click.native="goToPhysicalApi">
                  <div class="feature-icon">
                    <el-icon size="40"><connection /></el-icon>
                  </div>
                  <div class="feature-title">物理接口</div>
                  <div class="feature-desc">管理下游第三方服务接口</div>
                </el-card>
              </el-col>
              <el-col :span="6">
                <el-card shadow="hover" class="feature-card" @click.native="goToStrategyEngine">
                  <div class="feature-icon">
                    <el-icon size="40"><setting /></el-icon>
                  </div>
                  <div class="feature-title">策略引擎</div>
                  <div class="feature-desc">Groovy 脚本策略管理</div>
                </el-card>
              </el-col>
              <el-col :span="6">
                <el-card shadow="hover" class="feature-card" @click.native="goToInterfaceOrchestration">
                  <div class="feature-icon">
                    <el-icon size="40"><grid /></el-icon>
                  </div>
                  <div class="feature-title">接口编排</div>
                  <div class="feature-desc">逻辑与物理接口映射</div>
                </el-card>
              </el-col>
              <el-col :span="6">
                <el-card shadow="hover" class="feature-card" @click.native="goToHolographicLog">
                  <div class="feature-icon">
                    <el-icon size="40"><document /></el-icon>
                  </div>
                  <div class="feature-title">全息日志</div>
                  <div class="feature-desc">完整链路追踪日志</div>
                </el-card>
              </el-col>
            </el-row>
            
            <el-divider></el-divider>
            
            <h3>系统简介</h3>
            <p>天枢（TianShu）是一款金融级高可用 API 网关管理平台，基于全异步非阻塞架构设计，提供极简的路由编排、动态脚本清洗与秒级可观测性能力。</p>
            <p>作为微服务架构的统一流量入口，天枢网关具备以下核心优势：</p>
            <ul>
              <li><strong>多协议适配</strong> - 原生支持 HTTP/HTTPS、TCP Socket 透传，无缝对接 Spring Cloud (Nacos) 微服务体系</li>
              <li><strong>动态路由编排</strong> - 基于报文内容的智能条件路由，支持逻辑接口到物理接口的灵活映射与优先级调度</li>
              <li><strong>Groovy 沙箱引擎</strong> - 内置 AST 白名单安全沙箱，支持热插拔的 Pre/Post 拦截脚本，实现鉴权、验签、脱敏、报文篡改等复杂业务逻辑</li>
              <li><strong>异构报文转换</strong> - 自动抹平 XML/JSON 报文差异，统一降维为 Map 处理；基于 FreeMarker 模板按需组装定制化响应</li>
              <li><strong>金融级高可用</strong> - 支持逻辑层与物理层双重 Mock 挡板、幂等防重放、动态重试机制及全息调用链路追踪</li>
              <li><strong>实时监控大盘</strong> - 基于 Redis Pipeline 毫秒级时间分片聚合，无需额外部署 Prometheus/ClickHouse，即可实现实时 QPS、P99 耗时、全局成功率监控</li>
              <li><strong>极致性能表现</strong> - 单节点轻松支撑数万并发（QPS 30k+），万级并发下监控埋点对系统耗时的影响不足 2ms</li>
            </ul>
          </div>
        </el-card>
      </el-main>
      
      <el-footer>
        <p>© 2026 wenkaidev. All rights reserved.</p>
      </el-footer>
    </el-container>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Connection, Setting, Menu, Document } from '@element-plus/icons-vue'
import SystemHeader from '@/components/SystemHeader.vue'

const router = useRouter()
const user = ref({ username: '' })
const systemHeaderRef = ref(null)

onMounted(() => {
  const userInfo = localStorage.getItem('user')
  if (userInfo) {
    user.value = JSON.parse(userInfo)
  } else {
    router.push('/login')
  }
})

const handleLogout = () => {
  localStorage.removeItem('user')
  ElMessage.success('已退出登录')
  router.push('/login')
}

// 项目切换处理 (由 SystemHeader 组件触发)
const handleProjectChange = (projectCode) => {
  console.log('切换到项目:', projectCode)
}

const goToPhysicalApi = () => {
  router.push('/physical-api')
}

const goToStrategyEngine = () => {
  router.push('/strategy-engine')
}

const goToHolographicLog = () => {
  router.push('/holographic-log')
}

const goToInterfaceOrchestration = () => {
  router.push('/interface-orchestration')
}
</script>

<style scoped>
.home-container {
  height: 100vh;
}

.el-container {
  height: 100%;
}

.system-header {
  background: linear-gradient(90deg, #667eea 0%, #764ba2 100%);
  color: white;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 100%;
}

.logo-container {
  display: flex;
  align-items: center;
  gap: 12px;
}

.logo-icon {
  width: 40px;
  height: 40px;
  background: rgba(255, 255, 255, 0.2);
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  font-weight: bold;
  backdrop-filter: blur(10px);
}

.logo-text {
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 1px;
}

.header-content h1 {
  margin: 0;
  font-size: 24px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 15px;
}

.user-info span {
  font-size: 14px;
}

.el-main {
  background-color: #f0f2f5;
  padding: 20px;
}

.welcome-content {
  max-width: 1200px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.el-footer {
  background-color: #545c64;
  color: white;
  text-align: center;
  line-height: 60px;
}

h2, h3 {
  color: #303133;
  margin-bottom: 15px;
}

p {
  color: #606266;
  line-height: 1.6;
}

ul {
  color: #606266;
  line-height: 2;
  padding-left: 20px;
}

.el-divider {
  margin: 20px 0;
}

.feature-card {
  cursor: pointer;
  text-align: center;
  transition: all 0.3s;
  margin-bottom: 10px;
}

.feature-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.3);
}

.feature-icon {
  color: #409EFF;
  margin-bottom: 15px;
}

.feature-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
}

.feature-desc {
  font-size: 13px;
  color: #909399;
}
</style>
