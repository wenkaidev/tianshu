<template>
  <div class="holographic-log-container">
    <!-- 顶部导航栏 -->
    <SystemHeader ref="systemHeaderRef" @project-change="handleProjectChange" />

    <el-container class="main-container">
      <!-- 左侧菜单 -->
      <SidebarMenu />

      <!-- 主内容区 -->
      <el-main class="content-area">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span style="font-size: 18px; font-weight: bold;">全息日志</span>
            </div>
          </template>

          <!-- 搜索区 -->
          <el-form :inline="true" :model="searchForm" class="search-form">
            <el-form-item label="时间范围">
              <el-date-picker
                v-model="dateRange"
                type="datetimerange"
                range-separator="至"
                start-placeholder="开始时间"
                end-placeholder="结束时间"
                value-format="YYYY-MM-DD HH:mm:ss"
                style="width: 400px"
              />
            </el-form-item>
            <el-form-item label="全局追踪号">
              <el-input v-model="searchForm.traceId" placeholder="请输入 trace_id" clearable style="width: 200px" />
            </el-form-item>
            <el-form-item label="请求流水号">
              <el-input v-model="searchForm.requestId" placeholder="请输入 request_id" clearable style="width: 200px" />
            </el-form-item>
            <el-form-item label="逻辑接口Code">
              <el-input v-model="searchForm.logicalCode" placeholder="请输入逻辑接口Code" clearable style="width: 200px" />
            </el-form-item>
            <el-form-item label="执行状态">
              <el-select v-model="searchForm.statusCode" placeholder="请选择状态" clearable style="width: 180px">
                <el-option label="SUCCESS (成功)" value="SUCCESS" />
                <el-option label="MOCK (挡板)" value="MOCK" />
                <el-option label="CACHE_HIT (缓存命中)" value="CACHE_HIT" />
                <el-option label="ROUTE_MISS (路由失败)" value="ROUTE_MISS" />
                <el-option label="BLOCKED (防护阻断)" value="BLOCKED" />
                <el-option label="CONNECT_ERROR (连接失败)" value="CONNECT_ERROR" />
                <el-option label="TIMEOUT (超时)" value="TIMEOUT" />
                <el-option label="UNKNOWN (状态未知)" value="UNKNOWN" />
                <el-option label="ERROR (系统异常)" value="ERROR" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleSearch" :loading="loading">
                <el-icon><search /></el-icon>
                查询
              </el-button>
              <el-button @click="handleReset">
                <el-icon><refresh /></el-icon>
                重置
              </el-button>
            </el-form-item>
          </el-form>

          <!-- 数据表格 -->
          <el-table :data="tableData" v-loading="loading" stripe border style="width: 100%">
            <el-table-column prop="requestId" label="请求流水号" min-width="280">
              <template #default="{ row }">
                <div style="display: flex; align-items: center;">
                  <span>{{ row.requestId }}</span>
                  <el-icon 
                    class="copy-icon" 
                    @click="copyToClipboard(row.requestId)"
                    title="复制"
                  >
                    <copy-document />
                  </el-icon>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="traceId" label="全局追踪号" width="260">
              <template #default="{ row }">
                <el-tooltip :content="'业务单号：' + (row.bizNo || '无')" placement="top">
                  <div style="display: flex; align-items: center;">
                    <span>{{ row.traceId }}</span>
                    <el-icon 
                      class="copy-icon" 
                      @click="copyToClipboard(row.traceId)"
                      title="复制"
                    >
                      <copy-document />
                    </el-icon>
                  </div>
                </el-tooltip>
              </template>
            </el-table-column>
            <el-table-column label="流转路径" width="300">
              <template #default="{ row }">
                <div style="display: flex; align-items: center; gap: 8px;">
                  <el-tag type="primary" size="small">{{ row.logicalCode }}</el-tag>
                  <span>→</span>
                  <el-tag type="success" size="small">{{ row.physicalCode || '--' }}</el-tag>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="statusCode" label="状态" width="140" align="center">
              <template #default="{ row }">
                <el-tag :type="getStatusCodeTagType(row.statusCode)">
                  {{ getStatusLabel(row.statusCode) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="耗时" width="160" align="center">
              <template #default="{ row }">
                <span :style="{ color: getCostTimeColor(row.costTime), fontWeight: row.costTime >= 1000 ? 'bold' : 'normal' }">
                  总 {{ row.costTime }}ms / 下游 {{ row.physicalCostTime || 0 }}ms
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="请求时间" width="180" />
            <el-table-column label="操作" width="150" fixed="right" align="center">
              <template #default="{ row }">
                <el-button type="primary" size="small" @click="handleViewDetail(row)">
                  查看全息报文
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <!-- 分页 -->
          <div class="pagination">
            <el-pagination
              v-model:current-page="pagination.currentPage"
              v-model:page-size="pagination.pageSize"
              :page-sizes="[10, 20, 50, 100]"
              :total="pagination.total"
              layout="total, sizes, prev, pager, next, jumper"
              @size-change="handleSizeChange"
              @current-change="handleCurrentChange"
            />
          </div>
        </el-card>
      </el-main>
    </el-container>

    <!-- 详情抽屉 - 核心排障工作台 -->
    <el-drawer v-model="detailDrawerVisible" title="日志详情" size="70%" direction="rtl">
      <!-- 区块 1：溯源与状态头部 -->
      <div class="detail-header">
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px;">
          <h2 style="margin: 0; font-size: 20px;">全息报文详情：{{ currentDetail.requestId }}</h2>
          <el-tag :type="getStatusCodeTagType(currentDetail.statusCode)" size="large">
            {{ getStatusLabel(currentDetail.statusCode) }}
          </el-tag>
        </div>

        <el-descriptions :column="3" border>
          <el-descriptions-item label="Trace ID">{{ currentDetail.traceId }}</el-descriptions-item>
          <el-descriptions-item label="业务单号">{{ currentDetail.bizNo || '--' }}</el-descriptions-item>
          <el-descriptions-item label="客户端 IP">
            {{ currentDetail.clientIp || '--' }}
            <el-button 
              v-if="currentDetail.clientIp" 
              type="danger" 
              size="small" 
              link
              style="margin-left: 8px;"
              title="预留功能"
            >
              一键封禁此 IP
            </el-button>
          </el-descriptions-item>
          <el-descriptions-item label="网关节点 IP">{{ currentDetail.gatewayIp || '--' }}</el-descriptions-item>
          <el-descriptions-item label="命中的路由规则">{{ currentDetail.mappingCode || '--' }}</el-descriptions-item>
          <el-descriptions-item label="当前重试次数">{{ currentDetail.retryCount || 0 }}</el-descriptions-item>
          <el-descriptions-item label="天枢总耗时">{{ currentDetail.costTime }}ms</el-descriptions-item>
          <el-descriptions-item label="下游物理接口耗时">{{ currentDetail.physicalCostTime || 0 }}ms</el-descriptions-item>
          <el-descriptions-item label="请求时间">{{ currentDetail.createTime }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 区块 2：异常堆栈区（动态显示） -->
      <div v-if="currentDetail.errorMsg" class="error-stack">
        <div class="error-title">
          <el-icon><warning-filled /></el-icon>
          异常堆栈信息
        </div>
        <pre class="error-content">{{ currentDetail.errorMsg }}</pre>
      </div>

      <!-- 区块 3：全息报文展示区（4 个 Tab） -->
      <el-tabs v-model="activeTab" type="border-card" style="margin-top: 20px">
        <el-tab-pane name="platformReq">
          <template #label>
            <span>📥 平台入站请求</span>
          </template>
          <div class="code-viewer-toolbar">
            <el-button size="small" @click="formatCurrentCode('json')">
              <el-icon><magic-stick /></el-icon>
              格式化 JSON
            </el-button>
            <el-button size="small" @click="copyCurrentCode">
              <el-icon><copy-document /></el-icon>
              复制完整报文
            </el-button>
          </div>
          <div class="code-viewer">
            <pre class="code-block">{{ formattedCode.platformReq }}</pre>
          </div>
        </el-tab-pane>

        <el-tab-pane name="physicalReq">
          <template #label>
            <span>📤 物理外呼请求</span>
          </template>
          <div class="code-viewer-toolbar">
            <el-button size="small" @click="formatCurrentCode('json')">
              <el-icon><magic-stick /></el-icon>
              格式化 JSON
            </el-button>
            <el-button size="small" @click="formatCurrentCode('xml')">
              <el-icon><document /></el-icon>
              格式化 XML
            </el-button>
            <el-button size="small" @click="copyCurrentCode">
              <el-icon><copy-document /></el-icon>
              复制完整报文
            </el-button>
          </div>
          <div class="code-viewer">
            <pre class="code-block">{{ formattedCode.physicalReq }}</pre>
          </div>
        </el-tab-pane>

        <el-tab-pane name="physicalResp">
          <template #label>
            <span>📥 物理外呼响应</span>
          </template>
          <div class="code-viewer-toolbar">
            <el-button size="small" @click="formatCurrentCode('json')">
              <el-icon><magic-stick /></el-icon>
              格式化 JSON
            </el-button>
            <el-button size="small" @click="formatCurrentCode('xml')">
              <el-icon><document /></el-icon>
              格式化 XML
            </el-button>
            <el-button size="small" @click="copyCurrentCode">
              <el-icon><copy-document /></el-icon>
              复制完整报文
            </el-button>
          </div>
          <div class="code-viewer">
            <pre class="code-block">{{ formattedCode.physicalResp }}</pre>
          </div>
        </el-tab-pane>

        <el-tab-pane name="platformResp">
          <template #label>
            <span>📤 平台出站响应</span>
          </template>
          <div class="code-viewer-toolbar">
            <el-button size="small" @click="formatCurrentCode('json')">
              <el-icon><magic-stick /></el-icon>
              格式化 JSON
            </el-button>
            <el-button size="small" @click="copyCurrentCode">
              <el-icon><copy-document /></el-icon>
              复制完整报文
            </el-button>
          </div>
          <div class="code-viewer">
            <pre class="code-block">{{ formattedCode.platformResp }}</pre>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, Refresh, CopyDocument, MagicStick, Document, WarningFilled } from '@element-plus/icons-vue'
import axios from 'axios'
import SystemHeader from '@/components/SystemHeader.vue'
import SidebarMenu from '@/components/SidebarMenu.vue'

const router = useRouter()
const route = useRoute()
const systemHeaderRef = ref(null)
const loading = ref(false)
const detailDrawerVisible = ref(false)
const activeTab = ref('platformReq')

// 当前项目编码
const currentProjectCode = ref('')

// 搜索表单
const searchForm = reactive({
  traceId: '',
  requestId: '',
  logicalCode: '',
  statusCode: ''
})

// 时间范围
const dateRange = ref([])

// 表格数据
const tableData = ref([])

// 分页
const pagination = reactive({
  currentPage: 1,
  pageSize: 10,
  total: 0
})

// 当前详情数据
const currentDetail = reactive({
  id: null,
  requestId: '',
  traceId: '',
  bizNo: '',
  logicalCode: '',
  mappingCode: '',
  physicalCode: '',
  clientIp: '',
  gatewayIp: '',
  platformReq: '',
  platformResp: '',
  physicalReq: '',
  physicalResp: '',
  retryCount: 0,
  costTime: 0,
  physicalCostTime: 0,
  statusCode: '',
  errorMsg: '',
  createTime: ''
})

// 格式化后的代码
const formattedCode = reactive({
  platformReq: '',
  physicalReq: '',
  physicalResp: '',
  platformResp: ''
})

// 获取状态码的标签类型
const getStatusCodeTagType = (status) => {
  const types = {
    SUCCESS: 'success',
    MOCK: 'info',
    CACHE_HIT: 'success',
    TIMEOUT: 'warning',
    ROUTE_MISS: 'danger',
    ERROR: 'danger',
    BLOCKED: 'warning',
    CONNECT_ERROR: 'danger',
    UNKNOWN: 'info'
  }
  return types[status] || 'info'
}

// 获取状态标签文字
const getStatusLabel = (status) => {
  const labels = {
    SUCCESS: '成功',
    MOCK: '挡板',
    CACHE_HIT: '缓存命中',
    TIMEOUT: '超时',
    ROUTE_MISS: '路由失败',
    ERROR: '系统异常',
    BLOCKED: '防护阻断',
    CONNECT_ERROR: '连接失败',
    UNKNOWN: '状态未知'
  }
  return labels[status] || status
}

// 根据耗时返回颜色
const getCostTimeColor = (time) => {
  if (time < 100) return '#67C23A' // 绿色 - 快速
  if (time < 500) return '#E6A23C' // 橙色 - 一般
  if (time < 1000) return '#F56C6C' // 红色 - 慢
  return '#909399' // 灰色 - 极慢
}

// 复制到剪贴板
const copyToClipboard = async (text) => {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('已复制到剪贴板')
  } catch (err) {
    ElMessage.error('复制失败')
  }
}

// 格式化 JSON 或 XML
const formatJsonOrXml = (str, type = 'json') => {
  try {
    if (!str) return ''
    if (type === 'json') {
      const obj = typeof str === 'string' ? JSON.parse(str) : str
      return JSON.stringify(obj, null, 2)
    } else if (type === 'xml') {
      // 使用 DOMParser 进行正确的 XML 格式化
      const parser = new DOMParser()
      const xmlDoc = parser.parseFromString(str, 'text/xml')
      
      // 检查是否有解析错误
      const parseError = xmlDoc.querySelector('parsererror')
      if (parseError) {
        console.warn('XML 解析失败，使用备用方案')
        return formatXmlSimple(str)
      }
      
      return formatXmlNode(xmlDoc.documentElement, 0)
    }
    return str
  } catch (e) {
    console.error('XML 格式化失败:', e)
    return formatXmlSimple(str)
  }
}

// 简单的 XML 格式化备用方案
const formatXmlSimple = (str) => {
  let formatted = ''
  let indent = 0
  const tab = '  '
  
  // 在标签之间添加换行
  str = str.replace(/></g, '>\n<')
  const lines = str.split('\n')
  
  lines.forEach(line => {
    line = line.trim()
    if (!line) return
    
    // 如果是闭合标签，先减少缩进
    if (line.match(/^<\//)) {
      indent = Math.max(0, indent - 1)
    }
    
    // 添加当前行
    formatted += tab.repeat(indent) + line + '\n'
    
    // 如果是开始标签且不是自闭合标签，增加缩进
    // 排除 <?xml 声明和 </ 闭合标签
    if (line.match(/^<[^\/!?][^>]*[^/]>/) && !line.startsWith('<?')) {
      indent++
    }
  })
  
  return formatted.trim()
}

// 递归格式化 XML 节点
const formatXmlNode = (node, level) => {
  const indent = '  '.repeat(level)
  let result = ''
  
  // 处理元素节点
  if (node.nodeType === Node.ELEMENT_NODE) {
    const tagName = node.tagName
    const children = node.childNodes
    
    // 检查是否有子节点
    if (children.length === 0) {
      // 空元素
      result += `${indent}<${tagName}/>\n`
    } else if (children.length === 1 && children[0].nodeType === Node.TEXT_NODE) {
      // 只有文本内容
      const text = children[0].textContent.trim()
      result += `${indent}<${tagName}>${text}</${tagName}>\n`
    } else {
      // 有子元素
      result += `${indent}<${tagName}>\n`
      
      for (let i = 0; i < children.length; i++) {
        const child = children[i]
        if (child.nodeType === Node.ELEMENT_NODE) {
          result += formatXmlNode(child, level + 1)
        } else if (child.nodeType === Node.CDATA_SECTION_NODE) {
          result += `${indent}  <![CDATA[${child.textContent}]]>\n`
        }
      }
      
      result += `${indent}</${tagName}>\n`
    }
  }
  
  return result
}

// 格式化当前选中的代码
const formatCurrentCode = (type) => {
  const codeMap = {
    platformReq: currentDetail.platformReq,
    physicalReq: currentDetail.physicalReq,
    physicalResp: currentDetail.physicalResp,
    platformResp: currentDetail.platformResp
  }
  const code = codeMap[activeTab.value]
  if (!code) {
    ElMessage.warning('当前报文为空')
    return
  }
  formattedCode[activeTab.value] = formatJsonOrXml(code, type)
  ElMessage.success('格式化成功')
}

// 复制当前代码
const copyCurrentCode = async () => {
  const codeMap = {
    platformReq: currentDetail.platformReq,
    physicalReq: currentDetail.physicalReq,
    physicalResp: currentDetail.physicalResp,
    platformResp: currentDetail.platformResp
  }
  const code = codeMap[activeTab.value]
  if (!code) {
    ElMessage.warning('当前报文为空')
    return
  }
  await copyToClipboard(code)
}

// 处理项目切换
const handleProjectChange = (projectCode) => {
  console.log('切换到项目:', projectCode)
  currentProjectCode.value = projectCode
  loadData() // 重新加载数据
}

// 加载数据
const loadData = async () => {
  loading.value = true
  
  try {
    const params = {
      projectCode: currentProjectCode.value,
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize
    }
    
    if (searchForm.traceId) params.traceId = searchForm.traceId
    if (searchForm.requestId) params.requestId = searchForm.requestId
    if (searchForm.logicalCode) params.logicalCode = searchForm.logicalCode
    if (searchForm.statusCode) params.statusCode = searchForm.statusCode
    
    // 处理时间范围
    if (dateRange.value && dateRange.value.length === 2) {
      params.startTime = dateRange.value[0]
      params.endTime = dateRange.value[1]
    }
    
    const response = await axios.get('/api/transaction-log/list', { params })
    
    if (response.data.code === 200) {
      tableData.value = response.data.data.list || []
      pagination.total = response.data.data.total || 0
    } else {
      ElMessage.error(response.data.message || '查询失败')
      tableData.value = []
      pagination.total = 0
    }
  } catch (error) {
    console.error('查询失败:', error)
    ElMessage.error('查询失败：' + (error.response?.data?.message || error.message))
    tableData.value = []
    pagination.total = 0
  } finally {
    loading.value = false
  }
}

// 搜索
const handleSearch = () => {
  pagination.currentPage = 1
  loadData()
}

// 重置
const handleReset = () => {
  searchForm.traceId = ''
  searchForm.requestId = ''
  searchForm.logicalCode = ''
  searchForm.statusCode = ''
  dateRange.value = []
  // 默认选中今天
  const now = new Date()
  const today = now.toISOString().split('T')[0]
  dateRange.value = [`${today} 00:00:00`, `${today} 23:59:59`]
  loadData()
}

// 查看详情
const handleViewDetail = async (row) => {
  try {
    const response = await axios.get(`/api/transaction-log/detail/${row.id}`)
    
    if (response.data.code === 200) {
      const data = response.data.data
      Object.assign(currentDetail, data)
      
      // 初始化格式化后的代码
      formattedCode.platformReq = data.platformReq
      formattedCode.physicalReq = data.physicalReq
      formattedCode.physicalResp = data.physicalResp
      formattedCode.platformResp = data.platformResp
      
      detailDrawerVisible.value = true
      activeTab.value = 'platformReq'
    } else {
      ElMessage.error('查询详情失败')
    }
  } catch (error) {
    console.error('查询详情失败:', error)
    ElMessage.error('查询详情失败：' + (error.response?.data?.message || error.message))
  }
}

// 分页事件
const handleSizeChange = (size) => {
  pagination.pageSize = size
  loadData()
}

const handleCurrentChange = (page) => {
  pagination.currentPage = page
  loadData()
}

// 初始化
onMounted(() => {
  // 设置默认时间为今天
  const now = new Date()
  const today = now.toISOString().split('T')[0]
  dateRange.value = [`${today} 00:00:00`, `${today} 23:59:59`]
  
  // 从 SystemHeader 获取当前项目编码
  if (systemHeaderRef.value && systemHeaderRef.value.getCurrentProjectCode) {
    currentProjectCode.value = systemHeaderRef.value.getCurrentProjectCode() || ''
  }
  
  loadData()
})
</script>

<style scoped>
.holographic-log-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
}

.system-header {
  background: linear-gradient(90deg, #667eea 0%, #764ba2 100%);
  color: white;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  padding: 0 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-left,
.header-right {
  display: flex;
  align-items: center;
  gap: 15px;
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
  color: white;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 15px;
}

.project-selector {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  font-size: 14px;
  color: white;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
  color: white;
  font-size: 14px;
}

.main-container {
  flex: 1;
  overflow: hidden;
  display: flex;
}

.content-area {
  background-color: #f0f2f5;
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.search-form {
  margin-bottom: 20px;
}

.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

.detail-header {
  margin-bottom: 20px;
}

.code-viewer {
  background-color: #f5f7fa;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  padding: 15px;
  max-height: 500px;
  overflow-y: auto;
}

.code-viewer-toolbar {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-bottom: 10px;
  padding: 8px;
  background-color: #fafafa;
  border-radius: 4px 4px 0 0;
}

.code-block {
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 13px;
  line-height: 1.5;
  white-space: pre-wrap;
  word-wrap: break-word;
  margin: 0;
  color: #303133;
}

.empty-state {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 300px;
  background-color: #fafafa;
  border-radius: 4px;
}

.error-stack {
  margin-top: 20px;
  border: 1px solid #fde2e2;
  border-left: 4px solid #f56c6c;
  background-color: #fef0f0;
  border-radius: 4px;
  padding: 15px;
}

.error-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: bold;
  color: #f56c6c;
  margin-bottom: 10px;
  font-size: 14px;
}

.error-content {
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 12px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-wrap: break-word;
  margin: 0;
  color: #c02424;
  background-color: transparent;
  padding: 0;
}

.copy-icon {
  margin-left: 6px;
  cursor: pointer;
  color: #409EFF;
  font-size: 16px;
}

.copy-icon:hover {
  color: #66b1ff;
}

:deep(.el-descriptions__label) {
  font-weight: bold;
  width: 140px;
}

:deep(.el-drawer__header) {
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px solid #e4e7ed;
}

:deep(.el-drawer__body) {
  overflow-y: auto;
}

:deep(.el-tabs__item) {
  font-weight: 500;
}

:deep(.el-empty__description) {
  color: #909399;
  font-size: 14px;
}
</style>
