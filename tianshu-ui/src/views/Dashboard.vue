<template>
  <div class="dashboard-container">
    <!-- 顶部导航栏 -->
    <SystemHeader ref="systemHeaderRef" @project-change="handleProjectChange" />

    <el-container class="main-container">
      <!-- 左侧菜单 -->
      <SidebarMenu />

      <!-- 主内容区 -->
      <el-main class="content-area">
        <!-- 区域一：全局筛选区 -->
        <el-card shadow="never" class="filter-card">
          <div class="filter-bar">
            <div class="filter-item">
              <span class="filter-label">时间粒度：</span>
              <el-radio-group v-model="timeRangeType" size="small" @change="handleTimeRangeChange">
                <el-radio-button label="5m">最近 5 分钟</el-radio-button>
                <el-radio-button label="1h">最近 1 小时</el-radio-button>
                <el-radio-button label="today">今日</el-radio-button>
                <el-radio-button label="7d">近 7 天</el-radio-button>
                <el-radio-button label="custom">自定义</el-radio-button>
              </el-radio-group>
            </div>

            <div class="filter-item">
              <span class="filter-label">项目隔离：</span>
              <el-select v-model="selectedProject" placeholder="全部项目" size="small" style="width: 200px" @change="handleProjectChange">
                <el-option label="全部项目" value="" />
                <el-option v-for="proj in projectList" :key="proj" :label="proj" :value="proj" />
              </el-select>
            </div>

            <div class="filter-item">
              <span class="filter-label">自动刷新：</span>
              <el-switch v-model="autoRefresh" active-text="开" inactive-text="关" size="small" @change="toggleAutoRefresh" />
              <span class="refresh-interval" v-if="autoRefresh">{{ refreshInterval }}s/次</span>
            </div>
          </div>
        </el-card>

        <!-- 区域二：核心水位指标卡 (KPI Scorecards) -->
        <el-row :gutter="20" class="kpi-row">
          <el-col :span="6">
            <el-card shadow="hover" class="kpi-card">
              <div class="kpi-header">
                <el-icon class="kpi-icon"><data-line /></el-icon>
                <span class="kpi-title">实时流量 (QPS)</span>
              </div>
              <div class="kpi-value">{{ kpiMetrics.qps.toLocaleString() }}</div>
              <div class="kpi-subtitle">
                <span :class="{'trend-up': kpiMetrics.qpsTrend > 0, 'trend-down': kpiMetrics.qpsTrend < 0}">
                  {{ kpiMetrics.qpsTrend > 0 ? '↑' : '↓' }} {{ Math.abs(kpiMetrics.qpsTrend) }}%
                </span>
                <span>对比昨日同时段</span>
              </div>
            </el-card>
          </el-col>

          <el-col :span="6">
            <el-card shadow="hover" :class="['kpi-card', { 'kpi-warning': kpiMetrics.successRate < 99 }]">
              <div class="kpi-header">
                <el-icon class="kpi-icon"><circle-check /></el-icon>
                <span class="kpi-title">全局成功率</span>
              </div>
              <div class="kpi-value" :style="{ color: kpiMetrics.successRate < 99 ? '#F56C6C' : '#67C23A' }">
                {{ kpiMetrics.successRate.toFixed(2) }}%
              </div>
              <div class="kpi-subtitle">
                <span>阈值：< 99% 告警</span>
              </div>
            </el-card>
          </el-col>

          <el-col :span="6">
            <el-card shadow="hover" class="kpi-card">
              <div class="kpi-header">
                <el-icon class="kpi-icon"><timer /></el-icon>
                <span class="kpi-title">核心延迟水位 (P99)</span>
              </div>
              <div class="kpi-value">{{ kpiMetrics.latencyP99 }} ms</div>
              <div class="kpi-subtitle">
                <span>网关净耗时：{{ kpiMetrics.avgLatency }} ms</span>
              </div>
            </el-card>
          </el-col>

          <el-col :span="6">
            <el-card shadow="hover" class="kpi-card">
              <div class="kpi-header">
                <el-icon class="kpi-icon"><lock /></el-icon>
                <span class="kpi-title">拦截与阻断数</span>
              </div>
              <div class="kpi-value">{{ kpiMetrics.blockedCount }}</div>
              <div class="kpi-subtitle">
                <span>Mock 请求：{{ kpiMetrics.mockCount }}</span>
              </div>
            </el-card>
          </el-col>
        </el-row>

        <!-- 区域三：时序趋势分析 -->
        <el-row :gutter="20" class="chart-row">
          <el-col :span="24">
            <el-card shadow="never">
              <template #header>
                <div class="card-header">
                  <span class="chart-title">全盘流量与报错趋势</span>
                </div>
              </template>
              <div ref="trafficChartRef" style="height: 350px;"></div>
            </el-card>
          </el-col>
        </el-row>

        <el-row :gutter="20" class="chart-row">
          <el-col :span="24">
            <el-card shadow="never">
              <template #header>
                <div class="card-header">
                  <span class="chart-title">网关响应耗时趋势</span>
                </div>
              </template>
              <div ref="latencyChartRef" style="height: 350px;"></div>
            </el-card>
          </el-col>
        </el-row>

        <!-- 区域四：网关"红黑榜" (Top N Leaderboards) -->
        <el-row :gutter="20" class="leaderboard-row">
          <el-col :span="6">
            <el-card shadow="never" class="leaderboard-card">
              <template #header>
                <div class="card-header">
                  <el-icon><medal /></el-icon>
                  <span class="chart-title">流量霸主榜 TOP10</span>
                </div>
              </template>
              <el-table :data="volumeRanking" size="small" :show-header="true" height="400">
                <el-table-column type="index" label="排名" width="50" align="center" />
                <el-table-column prop="logicalCode" label="接口 CODE" min-width="150" />
                <el-table-column prop="totalRequest" label="调用总数" width="100" align="right">
                  <template #default="{ row }">
                    <span style="font-weight: bold; color: #409EFF">{{ row.totalRequest.toLocaleString() }}</span>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>
          </el-col>

          <el-col :span="6">
            <el-card shadow="never" class="leaderboard-card">
              <template #header>
                <div class="card-header">
                  <el-icon><Aim /></el-icon>
                  <span class="chart-title">龟速接口榜 TOP10</span>
                </div>
              </template>
              <el-table :data="slowestRanking" size="small" :show-header="true" height="400">
                <el-table-column type="index" label="排名" width="50" align="center" />
                <el-table-column prop="logicalCode" label="接口 CODE" min-width="150" />
                <el-table-column prop="avgLatency" label="平均耗时 (ms)" width="100" align="right">
                  <template #default="{ row }">
                    <span style="font-weight: bold; color: #F56C6C">{{ row.avgLatency?.toFixed(0) || 0 }}</span>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>
          </el-col>

          <el-col :span="6">
            <el-card shadow="never" class="leaderboard-card">
              <template #header>
                <div class="card-header">
                  <el-icon><warning-filled /></el-icon>
                  <span class="chart-title">异常重灾区 TOP10</span>
                </div>
              </template>
              <el-table :data="errorRanking" size="small" :show-header="true" height="400">
                <el-table-column type="index" label="排名" width="50" align="center" />
                <el-table-column prop="logicalCode" label="接口 CODE" min-width="150" />
                <el-table-column prop="errorRequest" label="错误次数" width="100" align="right">
                  <template #default="{ row }">
                    <span style="font-weight: bold; color: #F56C6C">{{ row.errorRequest.toLocaleString() }}</span>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>
          </el-col>

          <el-col :span="6">
            <el-card shadow="never" class="leaderboard-card">
              <template #header>
                <div class="card-header">
                  <el-icon><circle-close /></el-icon>
                  <span class="chart-title">限流封杀榜 TOP10</span>
                </div>
              </template>
              <el-table :data="blockedRanking" size="small" :show-header="true" height="400">
                <el-table-column type="index" label="排名" width="50" align="center" />
                <el-table-column prop="logicalCode" label="接口/IP" min-width="150" />
                <el-table-column prop="blockedRequest" label="拦截次数" width="100" align="right">
                  <template #default="{ row }">
                    <span style="font-weight: bold; color: #E6A23C">{{ row.blockedRequest.toLocaleString() }}</span>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>
          </el-col>
        </el-row>

        <!-- 区域五：生态分布透视 -->
        <el-row :gutter="20" class="pie-chart-row">
          <el-col :span="12">
            <el-card shadow="never">
              <template #header>
                <div class="card-header">
                  <span class="chart-title">网关状态码分布</span>
                </div>
              </template>
              <div ref="statusPieChartRef" style="height: 300px;"></div>
            </el-card>
          </el-col>

          <el-col :span="12">
            <el-card shadow="never">
              <template #header>
                <div class="card-header">
                  <span class="chart-title">下行协议分布</span>
                </div>
              </template>
              <div ref="protocolPieChartRef" style="height: 300px;"></div>
            </el-card>
          </el-col>
        </el-row>
      </el-main>
    </el-container>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { 
  DataLine, CircleCheck, Timer, Lock, Medal, Aim, WarningFilled, CircleClose 
} from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import axios from 'axios'
import SystemHeader from '@/components/SystemHeader.vue'
import SidebarMenu from '@/components/SidebarMenu.vue'

const systemHeaderRef = ref(null)
const loading = ref(false)

// 当前项目编码
const currentProjectCode = ref('')
const selectedProject = ref('')
const projectList = ref([])

// 时间范围配置
const timeRangeType = ref('5m')
const autoRefresh = ref(true)
const refreshInterval = ref(10) // 10 秒刷新一次
let refreshTimer = null

// KPI 指标数据
const kpiMetrics = reactive({
  qps: 0,
  qpsTrend: 0,
  successRate: 100,
  latencyP99: 0,
  avgLatency: 0,
  blockedCount: 0,
  mockCount: 0
})

// 排行榜数据
const volumeRanking = ref([])
const slowestRanking = ref([])
const errorRanking = ref([])
const blockedRanking = ref([])

// ECharts 实例
let trafficChart = null
let latencyChart = null
let statusPieChart = null
let protocolPieChart = null

// 处理时间范围变化
const handleTimeRangeChange = () => {
  console.log('切换时间范围:', timeRangeType.value)
  loadAllData()
}

// 处理项目切换
const handleProjectChange = (projectCode) => {
  currentProjectCode.value = projectCode || ''
  selectedProject.value = projectCode || ''
  console.log('切换到项目:', currentProjectCode.value)
  loadAllData()
}

// 切换自动刷新
const toggleAutoRefresh = () => {
  if (autoRefresh.value) {
    startAutoRefresh()
  } else {
    stopAutoRefresh()
  }
}

// 启动自动刷新
const startAutoRefresh = () => {
  stopAutoRefresh()
  refreshTimer = setInterval(() => {
    loadAllData()
  }, refreshInterval.value * 1000)
  console.log('[Dashboard] 启动自动刷新，间隔：', refreshInterval.value, '秒')
}

// 停止自动刷新
const stopAutoRefresh = () => {
  if (refreshTimer) {
    clearInterval(refreshTimer)
    refreshTimer = null
    console.log('[Dashboard] 停止自动刷新')
  }
}

// 加载所有数据
const loadAllData = async () => {
  loading.value = true
  
  try {
    await Promise.all([
      loadKpiMetrics(),
      loadVolumeRanking(),
      loadSlowestRanking(),
      loadErrorRanking(),
      loadBlockedRanking(),
      loadStatusDistribution()
    ])
    
    // TODO: 加载时序趋势图数据
    // loadTimeSeriesData()
    
  } catch (error) {
    console.error('[Dashboard] 加载数据失败:', error)
    ElMessage.error('加载监控数据失败：' + error.message)
  } finally {
    loading.value = false
  }
}

// 加载 KPI 指标
const loadKpiMetrics = async () => {
  try {
    const params = {
      minutes: timeRangeType.value === '5m' ? 5 : timeRangeType.value === '1h' ? 60 : 1440
    }
    if (currentProjectCode.value) {
      params.projectCode = currentProjectCode.value
    }
    
    const response = await axios.get('/api/dashboard/kpi-metrics', { params })
    
    if (response.data.code === 200) {
      const data = response.data.data
      kpiMetrics.qps = data.qps || 0
      kpiMetrics.qpsTrend = data.qpsTrend || 0
      kpiMetrics.successRate = data.successRate || 100
      kpiMetrics.latencyP99 = data.latencyP99 || 0
      kpiMetrics.avgLatency = data.avgLatency || 0
      kpiMetrics.blockedCount = data.blockedCount || 0
      kpiMetrics.mockCount = data.mockCount || 0
    }
  } catch (error) {
    console.error('[Dashboard] 加载 KPI 指标失败:', error)
  }
}

// 加载流量霸主榜
const loadVolumeRanking = async () => {
  try {
    const params = { rankingType: 'volume', limit: 10 }
    if (currentProjectCode.value) {
      params.projectCode = currentProjectCode.value
    }
    
    const response = await axios.get('/api/dashboard/topn', { params })
    
    if (response.data.code === 200) {
      volumeRanking.value = response.data.data || []
    }
  } catch (error) {
    console.error('[Dashboard] 加载流量榜失败:', error)
  }
}

// 加载龟速接口榜
const loadSlowestRanking = async () => {
  try {
    const params = { rankingType: 'slowest', limit: 10 }
    if (currentProjectCode.value) {
      params.projectCode = currentProjectCode.value
    }
    
    const response = await axios.get('/api/dashboard/topn', { params })
    
    if (response.data.code === 200) {
      // 将 latencyP95 字段映射为 avgLatency（后端临时用 P95 存储平均耗时）
      slowestRanking.value = (response.data.data || []).map(item => ({
        ...item,
        avgLatency: item.latencyP95
      }))
    }
  } catch (error) {
    console.error('[Dashboard] 加载龟速榜失败:', error)
  }
}

// 加载异常重灾区
const loadErrorRanking = async () => {
  try {
    const params = { rankingType: 'errors', limit: 10 }
    if (currentProjectCode.value) {
      params.projectCode = currentProjectCode.value
    }
    
    const response = await axios.get('/api/dashboard/topn', { params })
    
    if (response.data.code === 200) {
      errorRanking.value = response.data.data || []
    }
  } catch (error) {
    console.error('[Dashboard] 加载异常榜失败:', error)
  }
}

// 加载限流封杀榜
const loadBlockedRanking = async () => {
  try {
    const params = { rankingType: 'blocked', limit: 10 }
    if (currentProjectCode.value) {
      params.projectCode = currentProjectCode.value
    }
    
    const response = await axios.get('/api/dashboard/topn', { params })
    
    if (response.data.code === 200) {
      blockedRanking.value = response.data.data || []
    }
  } catch (error) {
    console.error('[Dashboard] 加载封杀榜失败:', error)
  }
}

// 加载状态码分布
const loadStatusDistribution = async () => {
  try {
    const params = { minutes: 60 }
    if (currentProjectCode.value) {
      params.projectCode = currentProjectCode.value
    }
    
    const response = await axios.get('/api/dashboard/status-distribution', { params })
    
    if (response.data.code === 200) {
      renderStatusPieChart(response.data.data || [])
    }
  } catch (error) {
    console.error('[Dashboard] 加载状态分布失败:', error)
  }
}

// 渲染状态码饼图
const renderStatusPieChart = (data) => {
  try {
    const chartDom = document.querySelector('.status-pie-chart')
    if (!chartDom) {
      console.warn('[Dashboard] 状态分布图表 DOM 不存在，跳过渲染')
      return
    }
    
    if (!statusPieChart) {
      statusPieChart = echarts.init(chartDom)
    }
    
    const option = {
      tooltip: {
        trigger: 'item',
        formatter: '{b}: {c} ({d}%)'
      },
      legend: {
        orient: 'vertical',
        left: 'left'
      },
      series: [
        {
          name: '状态码',
          type: 'pie',
          radius: '60%',
          data: data,
          emphasis: {
            itemStyle: {
              shadowBlur: 10,
              shadowOffsetX: 0,
              shadowColor: 'rgba(0, 0, 0, 0.5)'
            }
          }
        }
      ]
    }
    
    statusPieChart.setOption(option)
  } catch (error) {
    console.error('[Dashboard] 渲染状态分布图表失败:', error)
  }
}

// 初始化项目列表
const loadProjects = async () => {
  try {
    const response = await axios.get('/api/dashboard/projects')
    if (response.data.code === 200) {
      projectList.value = response.data.data || []
    }
  } catch (error) {
    console.error('[Dashboard] 加载项目列表失败:', error)
  }
}

// 初始化
onMounted(() => {
  console.log('[Dashboard] 组件已挂载')
  
  // 获取项目列表
  loadProjects()
  
  // 从 SystemHeader 获取当前项目编码
  if (systemHeaderRef.value && systemHeaderRef.value.getCurrentProjectCode) {
    currentProjectCode.value = systemHeaderRef.value.getCurrentProjectCode() || ''
    selectedProject.value = currentProjectCode.value
  }
  
  // 加载数据
  loadAllData()
  
  // 启动自动刷新
  if (autoRefresh.value) {
    startAutoRefresh()
  }
})

// 组件卸载时清理
onUnmounted(() => {
  console.log('[Dashboard] 组件即将卸载')
  stopAutoRefresh()
  
  if (trafficChart) trafficChart.dispose()
  if (latencyChart) latencyChart.dispose()
  if (statusPieChart) statusPieChart.dispose()
  if (protocolPieChart) protocolPieChart.dispose()
})
</script>

<style scoped>
.dashboard-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background-color: #f0f2f5;
}

.main-container {
  flex: 1;
  overflow: hidden;
  display: flex;
}

.content-area {
  padding: 10px;
  overflow-y: auto;
}

/* 筛选区样式 */
.filter-card {
  margin-bottom: 15px;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}

.filter-item {
  display: flex;
  align-items: center;
  gap: 10px;
}

.filter-label {
  font-size: 14px;
  font-weight: 500;
  color: #606266;
}

.refresh-interval {
  font-size: 12px;
  color: #909399;
  margin-left: 5px;
}

/* KPI 卡片样式 */
.kpi-row {
  margin-bottom: 15px;
}

.kpi-card {
  text-align: center;
  transition: all 0.3s;
}

.kpi-card:hover {
  transform: translateY(-5px);
}

.kpi-card.kpi-warning {
  animation: breathing 2s infinite;
}

@keyframes breathing {
  0%, 100% {
    box-shadow: 0 2px 12px 0 rgba(245, 108, 108, 0.3);
  }
  50% {
    box-shadow: 0 2px 12px 0 rgba(245, 108, 108, 0.6);
  }
}

.kpi-header {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-bottom: 15px;
}

.kpi-icon {
  font-size: 20px;
  color: #409EFF;
}

.kpi-title {
  font-size: 14px;
  font-weight: 500;
  color: #909399;
}

.kpi-value {
  font-size: 32px;
  font-weight: bold;
  color: #303133;
  margin-bottom: 10px;
}

.kpi-subtitle {
  font-size: 12px;
  color: #909399;
}

.trend-up {
  color: #F56C6C;
  font-weight: bold;
}

.trend-down {
  color: #67C23A;
  font-weight: bold;
}

/* 图表卡片样式 */
.chart-row {
  margin-bottom: 15px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.chart-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

/* 排行榜卡片样式 */
.leaderboard-row {
  margin-bottom: 15px;
}

.leaderboard-card .card-header {
  gap: 8px;
  align-items: center;
}

.leaderboard-card .card-header .el-icon {
  font-size: 18px;
  color: #E6A23C;
}

/* 饼图行样式 */
.pie-chart-row {
  margin-bottom: 15px;
}

/* 深度选择器：ECharts 容器 */
:deep(.echarts) {
  width: 100%;
  height: 100%;
}
</style>
