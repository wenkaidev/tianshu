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
                <el-radio-button value="5m">最近 5 分钟</el-radio-button>
                <el-radio-button value="30m">最近 30 分钟</el-radio-button>
                <el-radio-button value="1h">最近 1 小时</el-radio-button>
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
                <span>最大 QPS: {{ kpiMetrics.maxQps.toLocaleString() }}</span>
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
                <span class="kpi-title">平均响应耗时</span>
              </div>
              <div class="kpi-value">{{ kpiMetrics.avgCost }} ms</div>
              <div class="kpi-subtitle">
                <span>网关净耗时</span>
              </div>
            </el-card>
          </el-col>

          <el-col :span="6">
            <el-card shadow="hover" class="kpi-card">
              <div class="kpi-header">
                <el-icon class="kpi-icon"><lock /></el-icon>
                <span class="kpi-title">拦截与阻断数</span>
              </div>
              <div class="kpi-value">{{ kpiMetrics.blockedCount.toLocaleString() }}</div>
              <div class="kpi-subtitle">
                <span>累计阻断请求</span>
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
          <el-col :span="12">
            <el-card shadow="never" class="leaderboard-card">
              <template #header>
                <div class="card-header">
                  <el-icon><medal /></el-icon>
                  <span class="chart-title">流量霸主榜 TOP5</span>
                </div>
              </template>
              <el-table :data="volumeRanking" size="small" :show-header="true" height="400">
                <el-table-column type="index" label="排名" width="50" align="center" />
                <el-table-column prop="apiCode" label="接口 CODE" min-width="200" />
                <el-table-column prop="totalCount" label="调用总数" width="120" align="right">
                  <template #default="{ row }">
                    <span style="font-weight: bold; color: #409EFF">{{ row.totalCount?.toLocaleString() || 0 }}</span>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>
          </el-col>

          <el-col :span="12">
            <el-card shadow="never" class="leaderboard-card">
              <template #header>
                <div class="card-header">
                  <el-icon><Aim /></el-icon>
                  <span class="chart-title">龟速接口榜 TOP5</span>
                </div>
              </template>
              <el-table :data="slowestRanking" size="small" :show-header="true" height="400">
                <el-table-column type="index" label="排名" width="50" align="center" />
                <el-table-column prop="apiCode" label="接口 CODE" min-width="200" />
                <el-table-column prop="avgCost" label="平均耗时 (ms)" width="120" align="right">
                  <template #default="{ row }">
                    <span style="font-weight: bold; color: #F56C6C">{{ row.avgCost?.toLocaleString() || 0 }}</span>
                  </template>
                </el-table-column>
              </el-table>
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
  DataLine, CircleCheck, Timer, Lock, Medal, Aim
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
  maxQps: 0,
  successRate: 100,
  avgCost: 0,
  blockedCount: 0
})

// 排行榜数据
const volumeRanking = ref([])
const slowestRanking = ref([])

// ECharts 实例
let trafficChart = null
let latencyChart = null

// 图表 DOM 引用
const trafficChartRef = ref(null)
const latencyChartRef = ref(null)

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
  console.log('[Dashboard] 开始加载所有数据')
  
  try {
    await Promise.all([
      loadRealtimeDashboard()
    ])
    console.log('[Dashboard] 所有数据加载完成')
  } catch (error) {
    console.error('[Dashboard] 加载数据失败:', error)
    ElMessage.error('加载监控数据失败：' + error.message)
  } finally {
    loading.value = false
  }
}

// 加载实时大盘数据
const loadRealtimeDashboard = async () => {
  console.log('[Dashboard] 开始加载实时大盘数据，参数:', {
    minutes: timeRangeType.value,
    projectCode: currentProjectCode.value
  })
  
  try {
    const params = {
      minutes: timeRangeType.value === '5m' ? 5 : timeRangeType.value === '30m' ? 30 : 60
    }
    if (currentProjectCode.value) {
      params.projectCode = currentProjectCode.value
    }
    
    console.log('[Dashboard] 发送请求:', '/api/dashboard/realtime', params)
    const response = await axios.get('/api/dashboard/realtime', { params })
    console.log('[Dashboard] 收到响应:', response.data)
    
    if (response.data.code === 200) {
      const data = response.data.data
      console.log('[Dashboard] 解析数据:', data)
      
      // 填充 KPI 指标
      if (data.kpis) {
        kpiMetrics.qps = data.kpis.qps || 0
        kpiMetrics.maxQps = data.kpis.maxQps || 0
        kpiMetrics.successRate = data.kpis.successRate || 100
        kpiMetrics.avgCost = data.kpis.avgCost || 0
        kpiMetrics.blockedCount = data.kpis.blockedCount || 0
        console.log('[Dashboard] KPI 指标已更新:', kpiMetrics)
      }
      
      // 填充时序趋势图数据
      if (data.timeseries) {
        console.log('[Dashboard] 有时序数据，准备渲染图表')
        renderTrafficChart(data.timeseries)
        renderLatencyChart(data.timeseries)
      } else {
        console.warn('[Dashboard] 无时序数据')
      }
      
      // 填充排行榜数据
      if (data.ranks) {
        volumeRanking.value = data.ranks.topTraffic || []
        slowestRanking.value = data.ranks.slowestApi || []
        console.log('[Dashboard] 排行榜数据已更新')
      }
    } else {
      console.error('[Dashboard] 响应码错误:', response.data.code)
    }
  } catch (error) {
    console.error('[Dashboard] 加载实时大盘数据失败:', error)
  }
}

// 渲染流量趋势图
const renderTrafficChart = (timeseriesData) => {
  try {
    console.log('[Dashboard] 开始渲染流量趋势图，数据:', timeseriesData)
    const chartDom = trafficChartRef.value
    if (!chartDom) {
      console.warn('[Dashboard] 流量趋势图表 DOM 不存在，跳过渲染')
      return
    }
    
    console.log('[Dashboard] 获取到图表 DOM:', chartDom)
    
    // 兼容处理：后端可能返回 xaxisData 或 xAxisData
    const xAxisData = timeseriesData.xAxisData || timeseriesData.xaxisData || []
    const totalData = timeseriesData.totalData || []
    const errorData = timeseriesData.errorData || []
    
    if (!trafficChart) {
      trafficChart = echarts.init(chartDom)
      console.log('[Dashboard] 初始化 ECharts 实例')
    }
    
    // 检查数据是否为空
    if (xAxisData.length === 0) {
      console.warn('[Dashboard] X 轴数据为空')
    }
    if (totalData.length === 0) {
      console.warn('[Dashboard] 总请求数据为空')
    }
    
    const option = {
      tooltip: {
        trigger: 'axis',
        axisPointer: {
          type: 'cross'
        }
      },
      legend: {
        data: ['总请求数', '错误请求数']
      },
      grid: {
        left: '3%',
        right: '4%',
        bottom: '3%',
        containLabel: true
      },
      xAxis: {
        type: 'category',
        data: xAxisData,
        boundaryGap: false
      },
      yAxis: {
        type: 'value',
        scale: true
      },
      series: [
        {
          name: '总请求数',
          type: 'line',
          smooth: true,
          data: totalData,
          itemStyle: {
            color: '#409EFF'
          },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              {
                offset: 0,
                color: 'rgba(64, 158, 255, 0.5)'
              },
              {
                offset: 1,
                color: 'rgba(64, 158, 255, 0.05)'
              }
            ])
          }
        },
        {
          name: '错误请求数',
          type: 'line',
          smooth: true,
          data: errorData,
          itemStyle: {
            color: '#F56C6C'
          },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              {
                offset: 0,
                color: 'rgba(245, 108, 108, 0.5)'
              },
              {
                offset: 1,
                color: 'rgba(245, 108, 108, 0.05)'
              }
            ])
          }
        }
      ]
    }
    
    console.log('[Dashboard] 设置图表配置:', option)
    trafficChart.setOption(option)
    console.log('[Dashboard] 流量趋势图渲染完成')
  } catch (error) {
    console.error('[Dashboard] 渲染流量趋势图表失败:', error)
  }
}

// 渲染延迟趋势图
const renderLatencyChart = (timeseriesData) => {
  try {
    console.log('[Dashboard] 开始渲染延迟趋势图，数据:', timeseriesData)
    const chartDom = latencyChartRef.value
    if (!chartDom) {
      console.warn('[Dashboard] 延迟趋势图表 DOM 不存在，跳过渲染')
      return
    }
    
    console.log('[Dashboard] 获取到图表 DOM:', chartDom)
    
    // 兼容处理：后端可能返回 xaxisData 或 xAxisData
    const xAxisData = timeseriesData.xAxisData || timeseriesData.xaxisData || []
    const avgCostData = timeseriesData.avgCostData || []
    
    if (!latencyChart) {
      latencyChart = echarts.init(chartDom)
      console.log('[Dashboard] 初始化 ECharts 实例')
    }
    
    // 检查数据是否为空
    if (avgCostData.length === 0) {
      console.warn('[Dashboard] 平均耗时数据为空')
    }
    
    const option = {
      tooltip: {
        trigger: 'axis',
        axisPointer: {
          type: 'cross'
        }
      },
      grid: {
        left: '3%',
        right: '4%',
        bottom: '3%',
        containLabel: true
      },
      xAxis: {
        type: 'category',
        data: xAxisData,
        boundaryGap: false
      },
      yAxis: {
        type: 'value',
        name: '耗时 (ms)',
        scale: true
      },
      series: [
        {
          name: '平均耗时',
          type: 'line',
          smooth: true,
          data: avgCostData,
          itemStyle: {
            color: '#E6A23C'
          },
          lineStyle: {
            width: 3
          }
        }
      ]
    }
    
    console.log('[Dashboard] 设置图表配置:', option)
    latencyChart.setOption(option)
    console.log('[Dashboard] 延迟趋势图渲染完成')
  } catch (error) {
    console.error('[Dashboard] 渲染延迟趋势图表失败:', error)
  }
}

// 初始化项目列表
const loadProjects = async () => {
  try {
    const response = await axios.get('/api/project/list')
    if (response.data.code === 200) {
      // 从返回的项目列表中提取项目编码
      const projects = response.data.data || []
      projectList.value = projects.map(p => p.projectCode).filter(code => code)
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

/* 深度选择器：ECharts 容器 */
:deep(.echarts) {
  width: 100%;
  height: 100%;
}
</style>
