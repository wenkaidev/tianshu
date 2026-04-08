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
            <div class="intro-section">
              <h4>🎯 核心定位</h4>
              <p><strong>天枢（TianShu）——北斗七星之首，司北半球星空之导航。</strong></p>
              <p>作为一款企业级 API 出口网关与三方对接中台，天枢专注于解决系统集成、服务解耦与三方对接复杂度问题，为业务系统提供统一、稳定、安全的对外接口调用能力。</p>
              
              <h4>💡 解决什么问题</h4>
              <el-row :gutter="20" style="margin-top: 15px;">
                <el-col :span="12">
                  <div class="problem-card">
                    <div class="problem-title">🏗️ 终结“烟囱式”外部对接</div>
                    <div class="problem-pain"><strong>痛点：</strong>各业务线散落大量直连第三方的代码，重复造轮子，资产无法全局盘点</div>
                    <div class="problem-solution"><strong>解决：</strong>作为企业级统一出入口，收敛所有第三方服务调用，实现外部接口的资产化、集中式管理</div>
                  </div>
                </el-col>
                <el-col :span="12">
                  <div class="problem-card">
                    <div class="problem-title">🔗 打破内外网契约的强耦合</div>
                    <div class="problem-pain"><strong>痛点：</strong>下游外部接口一旦变更字段或 URL，内部所有调用方必须集体改代码发版</div>
                    <div class="problem-solution"><strong>解决：</strong>通过“逻辑接口”作为稳定的防腐层（ACL），外部物理接口的任何变动都被网关在底层消化，内部业务系统实现“零感知”</div>
                  </div>
                </el-col>
              </el-row>
              
              <el-row :gutter="20" style="margin-top: 15px;">
                <el-col :span="12">
                  <div class="problem-card">
                    <div class="problem-title">🌐 抹平多协议与异构报文壁垒</div>
                    <div class="problem-pain"><strong>痛点：</strong>外部系统协议繁杂（HTTP/TCP/SpringCloud），报文千奇百怪（XML/JSON/竖线分隔）</div>
                    <div class="problem-solution"><strong>解决：</strong>内置智能探针与转换引擎，结合 FreeMarker 响应模板，将所有异构报文“降维”统一为标准 JSON 内部模型</div>
                  </div>
                </el-col>
                <el-col :span="12">
                  <div class="problem-card">
                    <div class="problem-title">❄️ 阻断外部故障引发的“雪崩效应”</div>
                    <div class="problem-pain"><strong>痛点：</strong>某单一第三方通道宕机，导致网关线程池被打满，拖垮其他正常业务线</div>
                    <div class="problem-solution"><strong>解决：</strong>引入基于 Sentinel 的物理接口级精准熔断与隔离，辅以动态重试与双层 Mock 机制，即使下游全挂也能优雅降级</div>
                  </div>
                </el-col>
              </el-row>
              
              <el-row :gutter="20" style="margin-top: 15px;">
                <el-col :span="12">
                  <div class="problem-card">
                    <div class="problem-title">⚡ 化解突发洪峰导致的系统瘫痪</div>
                    <div class="problem-pain"><strong>痛点：</strong>大促秒杀等瞬时高并发场景下，同步等待外部慢接口会导致系统连接数耗尽而 OOM</div>
                    <div class="problem-solution"><strong>解决：</strong>支持业务级纯异步分发 (Fire-and-Forget)，网关毫秒级响应受理成功，后台独立线程池异步排队执行，实现极致的“削峰填谷”</div>
                  </div>
                </el-col>
                <el-col :span="12">
                  <div class="problem-card">
                    <div class="problem-title">🔄 消除复杂业务的硬编码路由</div>
                    <div class="problem-pain"><strong>痛点：</strong>诸如“大额走专线，小额走普通通道”的业务路由逻辑硬编码在业务系统中，难以维护</div>
                    <div class="problem-solution"><strong>解决：</strong>提供基于报文内容的动态路由与编排引擎，通过 Groovy 脚本实时解析请求参数，实现智能动态分发</div>
                  </div>
                </el-col>
              </el-row>
              
              <el-row :gutter="20" style="margin-top: 15px;">
                <el-col :span="12">
                  <div class="problem-card">
                    <div class="problem-title">🚀 摆脱规则变更对系统发版的依赖</div>
                    <div class="problem-pain"><strong>痛点：</strong>修改一个路由条件、新增一个拦截规则，都需要走漫长的代码发布流程</div>
                    <div class="problem-solution"><strong>解决：</strong>全面对接 Nacos 配置中心，无论是添加前置加签策略、后置清洗脚本，还是调整熔断阈值，均支持运行时热更新、即刻生效</div>
                  </div>
                </el-col>
                <el-col :span="12">
                  <div class="problem-card">
                    <div class="problem-title">🛡️ 解决数据越权与隐私泄露风险</div>
                    <div class="problem-pain"><strong>痛点：</strong>外部系统返回的敏感数据（如明文手机号、密码等）直接穿透到内部，存在极大的安全合规风险</div>
                    <div class="problem-solution"><strong>解决：</strong>内置极度安全的 Groovy AST 双向沙箱，利用前置策略完成统一加签/验签，利用后置策略在网关层完成敏感数据的强制抹除与脱敏</div>
                  </div>
                </el-col>
              </el-row>
              
              <el-row :gutter="20" style="margin-top: 15px;">
                <el-col :span="12">
                  <div class="problem-card">
                    <div class="problem-title">🔍 破局跨系统调用的“黑盒调试”困境</div>
                    <div class="problem-pain"><strong>痛点：</strong>跨系统出问题时，内部与第三方互相扯皮，由于报文流失导致死无对证</div>
                    <div class="problem-solution"><strong>解决：</strong>全局注入 TraceId，提供全息调用快照追踪，完整记录请求原始报文、网关清洗快照、物理层真实往返报文，一键定位故障根因</div>
                  </div>
                </el-col>
              </el-row>
              
              <h4>✨ 核心价值</h4>
              <el-row :gutter="20" style="margin-top: 15px;">
                <el-col :span="8">
                  <el-card shadow="hover" class="value-card">
                    <div class="value-title">🔌 统一出口网关</div>
                    <div class="value-desc">所有对外部系统的调用统一收口，集中管理认证、限流、监控等横切关注点</div>
                  </el-card>
                </el-col>
                <el-col :span="8">
                  <el-card shadow="hover" class="value-card">
                    <div class="value-title">🛡️ 故障隔离保护</div>
                    <div class="value-desc">物理接口熔断、超时控制、降级策略，防止第三方故障雪崩影响核心业务</div>
                  </el-card>
                </el-col>
                <el-col :span="8">
                  <el-card shadow="hover" class="value-card">
                    <div class="value-title">🔄 灵活编排适配</div>
                    <div class="value-desc">Groovy 脚本动态处理报文转换、字段映射、业务校验，无需修改代码即可适配新接口</div>
                  </el-card>
                </el-col>
              </el-row>
              
              <h4>🚀 技术亮点</h4>
              <ul>
                <li><strong>标准 Spring Cloud 微服务架构</strong> - 基于 Spring Boot 3.2 + Spring Cloud 构建，天然支持 Nacos 服务发现与配置中心，可快速集成到现有微服务体系，零学习成本部署</li>
                <li><strong>责任链模式 + 异步线程池</strong> - 基于 Filter Chain 设计，通过自定义 ThreadPoolTaskExecutor线程池处理请求，配合 ContextAwareSupplier 解决 ThreadLocal 跨线程传递问题</li>
                <li><strong>JVM 本地缓存 + Redis Pub/Sub 热更新</strong> - ConcurrentHashMap 存储配置实现 O(1) 极速查询，通过 Redis 消息监听器实现秒级配置热刷新，无需重启服务</li>
                <li><strong>Sentinel 熔断降级</strong> - 集成 Alibaba Sentinel，支持物理接口级别的异常比例/响应时间熔断，防止第三方故障雪崩影响核心业务</li>
                <li><strong>模板方法 + 策略模式</strong> - AbstractProtocolInvoker 统一处理超时、日志、异常翻译，Http/OpenFeign/Custom 等协议执行器按需扩展，支持 TCP Socket 透传与 Spring Cloud Nacos 微服务调用</li>
                <li><strong>Groovy AST 安全沙箱</strong> - 白名单机制限制脚本可访问的类与方法，Pre/Post 拦截器动态处理鉴权、验签、报文转换，避免硬编码</li>
                <li><strong>异步日志批量入库</strong> - ArrayBlockingQueue (10000容量) + @Scheduled 定时任务，每 1 秒 drainTo 批量抽取 500 条日志写入 MySQL</li>
                <li><strong>Redis Pipeline 监控聚合</strong> - LongAdder 内存蓄水池规避 CAS 冲突，每 3 秒通过 executePipelined 将数百次网络 I/O 压缩为 1 次，HINCRBY 原子累加 QPS/成功率/耗时指标，TTL 自动过期</li>
                <li><strong>OkHttp 连接池复用</strong> - 全局 ConnectionPool (200 空闲连接, 5 分钟保活)，动态接口级超时覆盖，禁用重定向保障幂等性</li>
                <li><strong>双重 Mock 挡板机制</strong> - 逻辑层 Mock (Order 20) 快速返回测试数据中断责任链，物理层 Mock (Order 50) 模拟下游响应继续执行后置过滤器</li>
              </ul>
            </div>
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

.intro-section {
  margin-top: 10px;
}

.intro-section h4 {
  color: #409EFF;
  font-size: 18px;
  margin: 25px 0 12px 0;
  padding-bottom: 8px;
  border-bottom: 2px solid #e4e7ed;
}

.intro-section h4:first-child {
  margin-top: 0;
}

.value-card {
  text-align: center;
  transition: all 0.3s;
  height: 100%;
  cursor: default;
}

.value-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 6px 16px rgba(64, 158, 255, 0.25);
}

.value-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 10px;
}

.value-desc {
  font-size: 13px;
  color: #606266;
  line-height: 1.6;
}
</style>
