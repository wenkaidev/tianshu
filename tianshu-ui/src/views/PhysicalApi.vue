<template>
  <div class="physical-api-container">
    <!-- 顶部导航栏 -->
    <SystemHeader ref="systemHeaderRef" @project-change="handleProjectChange" />

    <el-container class="main-container">
      <!-- 左侧菜单 -->
      <SidebarMenu />

      <!-- 主内容区 -->
      <el-main class="content-area">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>物理接口管理</span>
            </div>
          </template>

          <!-- 搜索区 -->
          <el-form :model="searchForm" inline class="search-form">
            <el-form-item label="物理接口 CODE">
              <el-input
                v-model="searchForm.physicalCode"
                placeholder="请输入物理接口 CODE"
                clearable
              />
            </el-form-item>
            <el-form-item label="接口名称">
              <el-input
                v-model="searchForm.apiName"
                placeholder="请输入接口名称"
                clearable
              />
            </el-form-item>
            <el-form-item label="协议类型">
              <el-select v-model="searchForm.protocolType" placeholder="请选择协议类型" clearable>
                <el-option label="HTTP" value="HTTP" />
                <el-option label="TCP" value="TCP" />
                <el-option label="CUSTOM" value="CUSTOM" />
                <el-option label="OpenFeign" value="OpenFeign" />
                <el-option label="Dubbo" value="Dubbo" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleSearch">
                <el-icon><search /></el-icon>
                查询
              </el-button>
              <el-button @click="handleReset">
                <el-icon><refresh /></el-icon>
                重置
              </el-button>
              <el-button type="success" @click="handleAdd">
                <el-icon><plus /></el-icon>
                新增
              </el-button>
            </el-form-item>
          </el-form>

          <!-- 表格区 -->
          <el-table
            :data="tableData"
            style="width: 100%"
            v-loading="loading"
            border
            :row-class-name="getRowClassName"
          >
            <el-table-column prop="physicalCode" label="物理 CODE" min-width="180" />
            <el-table-column prop="apiName" label="接口名称" min-width="200" />
            <el-table-column prop="protocolType" label="协议类型" width="100">
              <template #default="{ row }">
                <el-tag :type="getProtocolTagType(row.protocolType)">
                  {{ row.protocolType }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="目标地址" min-width="250" show-overflow-tooltip>
              <template #default="{ row }">
                <span v-if="row.protocolType === 'HTTP'">{{ row.requestUrl }}</span>
                <span v-else-if="row.protocolType === 'TCP'">{{ row.targetIp }}:{{ row.targetPort }}</span>
                <span v-else-if="row.protocolType === 'CUSTOM'">{{ row.customClassName }}</span>
                <span v-else-if="row.protocolType === 'OpenFeign'">{{ row.serviceName }}{{ row.servicePath }}</span>
                <span v-else-if="row.protocolType === 'Dubbo'">{{ row.dubboInterface }}#{{ row.dubboMethod }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="isMock" label="Mock 状态" width="100">
              <template #default="{ row }">
                <el-switch
                  v-model="row.isMock"
                  :active-value="1"
                  :inactive-value="0"
                  @change="handleMockChange(row)"
                  inline-prompt
                  active-text="开"
                  inactive-text="关"
                />
              </template>
            </el-table-column>
            <el-table-column prop="updateTime" label="更新时间" width="180" />
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
                <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <!-- 分页 -->
          <el-pagination
            v-model:current-page="pagination.currentPage"
            v-model:page-size="pagination.pageSize"
            :total="pagination.total"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
            class="pagination"
          />
        </el-card>
      </el-main>
    </el-container>

    <!-- 新增/编辑表单 Drawer -->
    <el-drawer
      v-model="dialogVisible"
      :title="dialogTitle"
      size="800px"
      @close="handleDialogClose"
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="140px"
      >
        <!-- 区块 1: 基础身份信息 -->
        <el-divider content-position="left">基础身份信息</el-divider>
        
        <el-form-item label="物理 CODE" prop="physicalCode">
          <el-input
            v-model="formData.physicalCode"
            placeholder="项目内唯一，建议使用大写字母加下划线，如 WX_PAY_V1"
            :disabled="isEdit"
          />
        </el-form-item>

        <el-form-item label="接口名称" prop="apiName">
          <el-input
            v-model="formData.apiName"
            placeholder="请输入接口名称"
          />
        </el-form-item>

        <!-- 区块 2: 协议与网络层配置 -->
        <el-divider content-position="left">协议与网络层配置</el-divider>

        <el-form-item label="协议类型" prop="protocolType">
          <el-radio-group v-model="formData.protocolType" @change="handleProtocolChange">
            <el-radio-button value="HTTP">HTTP</el-radio-button>
            <el-radio-button value="TCP">TCP</el-radio-button>
            <el-radio-button value="CUSTOM">CUSTOM</el-radio-button>
            <el-radio-button value="OpenFeign">OpenFeign</el-radio-button>
            <el-radio-button value="Dubbo">Dubbo</el-radio-button>
          </el-radio-group>
        </el-form-item>

        <!-- 联动状态 A: HTTP 协议 -->
        <template v-if="formData.protocolType === 'HTTP'">
          <el-form-item label="请求地址" prop="requestUrl">
            <el-input
              v-model="formData.requestUrl"
              placeholder="支持 http/https"
              type="textarea"
              :rows="3"
            />
          </el-form-item>

          <el-form-item label="Content-Type" prop="httpContentType">
            <el-select
              v-model="formData.httpContentType"
              placeholder="请选择或输入 Content-Type"
              allow-create
              filterable
              style="width: 100%"
            >
              <el-option label="application/json" value="application/json" />
              <el-option label="application/xml" value="application/xml" />
              <el-option label="text/plain" value="text/plain" />
              <el-option label="application/x-www-form-urlencoded" value="application/x-www-form-urlencoded" />
            </el-select>
          </el-form-item>

          <el-form-item label="建连超时 (ms)" prop="connectTimeoutMs">
            <el-input-number
              v-model="formData.connectTimeoutMs"
              :min="1000"
              :max="30000"
              :step="100"
              style="width: 100%"
            />
          </el-form-item>

          <el-form-item label="读取超时 (ms)" prop="readTimeoutMs">
            <el-input-number
              v-model="formData.readTimeoutMs"
              :min="1000"
              :max="60000"
              :step="100"
              style="width: 100%"
            />
          </el-form-item>
        </template>

        <!-- 联动状态 B: TCP 协议 -->
        <template v-if="formData.protocolType === 'TCP'">
          <el-form-item label="目标 IP" prop="targetIp">
            <el-input
              v-model="formData.targetIp"
              placeholder="请输入 IPv4/IPv6 地址"
            />
          </el-form-item>

          <el-form-item label="目标端口" prop="targetPort">
            <el-input-number
              v-model="formData.targetPort"
              :min="1"
              :max="65535"
              style="width: 100%"
              placeholder="请输入目标端口"
            />
          </el-form-item>

          <el-form-item label="报文字符集" prop="tcpCharset">
            <el-select v-model="formData.tcpCharset" placeholder="请选择字符集" style="width: 100%">
              <el-option label="UTF-8" value="UTF-8" />
              <el-option label="GBK" value="GBK" />
              <el-option label="ISO-8859-1" value="ISO-8859-1" />
            </el-select>
          </el-form-item>

          <el-form-item label="长度域字节数" prop="tcpLengthFieldLength">
            <el-select v-model="formData.tcpLengthFieldLength" placeholder="请选择长度域字节数" style="width: 100%">
              <el-option :label="2" :value="2" />
              <el-option :label="4" :value="4" />
              <el-option :label="8" :value="8" />
            </el-select>
          </el-form-item>

          <el-form-item label="长度计算方式" prop="tcpLengthCalcType">
            <el-select v-model="formData.tcpLengthCalcType" placeholder="请选择长度计算方式" style="width: 100%">
              <el-option label="1-字节长度" value="BYTE_LENGTH" />
              <el-option label="2-字符串长度" value="STRING_LENGTH" />
            </el-select>
          </el-form-item>

          <el-form-item label="建连超时 (ms)" prop="connectTimeoutMs">
            <el-input-number
              v-model="formData.connectTimeoutMs"
              :min="1000"
              :max="30000"
              :step="100"
              style="width: 100%"
            />
          </el-form-item>

          <el-form-item label="读取超时 (ms)" prop="readTimeoutMs">
            <el-input-number
              v-model="formData.readTimeoutMs"
              :min="1000"
              :max="60000"
              :step="100"
              style="width: 100%"
            />
          </el-form-item>
        </template>

        <!-- 联动状态 C: CUSTOM 协议 -->
        <template v-if="formData.protocolType === 'CUSTOM'">
          <el-form-item label="自定义类全限定名" prop="customClassName">
            <el-input
              v-model="formData.customClassName"
              placeholder="例如：com.tianshu.gateway.invoker.SpecialBankInvoker"
            />
          </el-form-item>
        </template>

        <!-- 联动状态 D: OpenFeign 协议 -->
        <template v-if="formData.protocolType === 'OpenFeign'">
          <el-form-item label="注册中心类型" prop="registryType">
            <el-select v-model="formData.registryType" placeholder="请选择注册中心类型" style="width: 100%">
              <el-option label="NACOS" value="NACOS" />
              <el-option label="ZOOKEEPER" value="ZOOKEEPER" />
              <el-option label="本地网关" value="LOCAL" />
            </el-select>
          </el-form-item>

          <el-form-item label="注册中心地址" prop="registryUrl">
            <el-input
              v-model="formData.registryUrl"
              placeholder="如：192.168.1.1:8848（跨集群寻址使用）"
            />
          </el-form-item>

          <el-form-item label="Nacos 命名空间 ID" prop="nacosNamespace">
            <el-input
              v-model="formData.nacosNamespace"
              placeholder="多租户隔离使用"
            />
          </el-form-item>

          <el-form-item label="Nacos 服务分组" prop="nacosGroup">
            <el-input
              v-model="formData.nacosGroup"
              placeholder="默认：DEFAULT_GROUP"
            />
          </el-form-item>

          <el-form-item label="服务名" prop="serviceName">
            <el-input
              v-model="formData.serviceName"
              placeholder="如：user-service"
            />
          </el-form-item>

          <el-form-item label="服务路径" prop="servicePath">
            <el-input
              v-model="formData.servicePath"
              placeholder="如：/api/v1/users"
            />
          </el-form-item>
        </template>

        <!-- 联动状态 E: DUBBO 协议 -->
        <template v-if="formData.protocolType === 'Dubbo'">
          <el-form-item label="注册中心类型" prop="registryType">
            <el-select v-model="formData.registryType" placeholder="请选择注册中心类型" style="width: 100%">
              <el-option label="NACOS" value="NACOS" />
              <el-option label="ZOOKEEPER" value="ZOOKEEPER" />
              <el-option label="本地网关" value="LOCAL" />
            </el-select>
          </el-form-item>

          <el-form-item label="注册中心地址" prop="registryUrl">
            <el-input
              v-model="formData.registryUrl"
              placeholder="如：192.168.1.1:8848（跨集群寻址使用）"
            />
          </el-form-item>

          <el-form-item label="Dubbo 接口全限定名" prop="dubboInterface">
            <el-input
              v-model="formData.dubboInterface"
              placeholder="如：com.tianshu.UserService"
            />
          </el-form-item>

          <el-form-item label="Dubbo 方法名" prop="dubboMethod">
            <el-input
              v-model="formData.dubboMethod"
              placeholder="如：getUserInfo"
            />
          </el-form-item>

          <el-form-item label="Dubbo 服务版本" prop="dubboVersion">
            <el-input
              v-model="formData.dubboVersion"
              placeholder="如：1.0.0"
            />
          </el-form-item>

          <el-form-item label="Dubbo 服务分组" prop="dubboGroup">
            <el-input
              v-model="formData.dubboGroup"
              placeholder="请输入 Dubbo 服务分组"
            />
          </el-form-item>

          <el-form-item label="Dubbo 方法参数类型全集" prop="dubboParamTypes">
            <el-input
              v-model="formData.dubboParamTypes"
              type="textarea"
              :rows="3"
              placeholder="逗号分隔，如：java.lang.String,java.lang.Integer"
            />
          </el-form-item>
        </template>

        <!-- 区块 3: 报文组装模板 -->
        <el-divider content-position="left">报文组装模板</el-divider>

        <el-form-item label="请求报文模板" prop="requestTemplate">
          <el-input
            v-model="formData.requestTemplate"
            type="textarea"
            :rows="8"
            placeholder="请在此编写发送给下游的最终报文结构，支持 ${变量名} 语法注入前置策略中处理好的变量。"
          />
        </el-form-item>

        <!-- 区块 4: Mock 与挡板测试区 -->
        <el-divider content-position="left">Mock 与挡板测试</el-divider>

        <el-form-item label="物理层 Mock 开关">
          <el-switch
            v-model="formData.isMock"
            :active-value="1"
            :inactive-value="0"
            inline-prompt
            active-text="开"
            inactive-text="关"
          />
        </el-form-item>

        <el-form-item
          v-if="formData.isMock === 1"
          label="Mock 响应报文"
          prop="mockResponse"
        >
          <el-input
            v-model="formData.mockResponse"
            type="textarea"
            :rows="10"
            placeholder="开启后，网关将不再发起真实网络调用，直接返回此处的报文作为物理响应。"
          />
          <div class="form-tip">注意：开启物理接口 Mock 意味着整个下游被截断，请谨慎使用！</div>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">
          保存
        </el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Search,
  Refresh,
  Plus,
  Connection
} from '@element-plus/icons-vue'
import request from '@/utils/request'
import SystemHeader from '@/components/SystemHeader.vue'
import SidebarMenu from '@/components/SidebarMenu.vue'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref(null)
const systemHeaderRef = ref(null)
const currentProjectCode = ref('')

// 新增项目相关
const projectDialogVisible = ref(false)
const projectSubmitting = ref(false)
const projectFormRef = ref(null)

// 搜索表单
const searchForm = reactive({
  physicalCode: '',
  apiName: '',
  protocolType: ''
})

// 表格数据
const tableData = ref([])

// 分页
const pagination = reactive({
  currentPage: 1,
  pageSize: 10,
  total: 0
})

// 表单数据
const formData = reactive({
  physicalCode: '',
  apiName: '',
  protocolType: '',
  requestUrl: '',
  httpContentType: '',
  targetIp: '',
  targetPort: null,
  tcpCharset: 'UTF-8',
  tcpLengthFieldLength: 2,
  tcpLengthCalcType: '',
  customClassName: '',
  connectTimeoutMs: 3000,
  readTimeoutMs: 5000,
  requestTemplate: '',
  isMock: 0,
  mockResponse: '',
  // OpenFeign 和 DUBBO 相关字段
  serviceName: '',
  servicePath: '',
  registryType: '',
  registryUrl: '',
  nacosNamespace: '',
  nacosGroup: '',
  dubboInterface: '',
  dubboMethod: '',
  dubboVersion: '',
  dubboGroup: '',
  dubboParamTypes: ''
})

// 表单验证规则
const formRules = reactive({
  physicalCode: [
    { required: true, message: '请输入物理 CODE', trigger: 'blur' }
  ],
  apiName: [
    { required: true, message: '请输入接口名称', trigger: 'blur' }
  ],
  protocolType: [
    { required: true, message: '请选择协议类型', trigger: 'change' }
  ],
  requestUrl: [
    { required: true, message: '请输入请求地址', trigger: 'blur' }
  ],
  targetIp: [
    { required: true, message: '请输入目标 IP', trigger: 'blur' },
    { 
      pattern: /^((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$/, 
      message: '请输入正确的 IPv4 地址格式', 
      trigger: 'blur' 
    }
  ],
  targetPort: [
    { required: true, message: '请输入目标端口', trigger: 'blur' }
  ],
  customClassName: [
    { required: true, message: '请输入自定义类名', trigger: 'blur' }
  ]
})

// 计算对话框标题
const dialogTitle = computed(() => (isEdit.value ? '编辑物理接口' : '新增物理接口'))

// 获取协议类型的标签颜色
const getProtocolTagType = (protocol) => {
  const types = {
    HTTP: 'success',      // 绿色
    TCP: 'warning',       // 橙色
    CUSTOM: 'info',       // 灰色
    OpenFeign: 'primary', // 蓝色
    Dubbo: 'danger'       // 红色
  }
  return types[protocol] || 'info'
}

// 获取表格行样式 (Mock 开启的行显示警告色)
const getRowClassName = ({ row }) => {
  if (row.isMock === 1) {
    return 'mock-warning-row'
  }
  return ''
}

// Mock 开关变更处理
const handleMockChange = (row) => {
  const action = row.isMock === 1 ? '开启' : '关闭'
  
  if (row.isMock === 1) {
    // 开启 Mock 时需要二次确认
    ElMessageBox.confirm(
      `确定要${action}物理接口 "${row.apiName}" 的 Mock 功能吗？开启后将不再发起真实网络调用！`,
      'Mock 警告',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    ).then(() => {
      updateMockStatus(row)
    }).catch(() => {
      // 用户取消，恢复状态
      row.isMock = row.isMock === 1 ? 0 : 1
    })
  } else {
    // 关闭 Mock 直接更新
    updateMockStatus(row)
  }
}

// 更新 Mock 状态
const updateMockStatus = (row) => {
  request.post('/physical-api/save', {
    id: row.id,
    projectCode: row.projectCode,
    physicalCode: row.physicalCode,
    apiName: row.apiName,
    protocolType: row.protocolType,
    isMock: row.isMock
  })
  .then(response => {
    // response 已经是解包后的数据
    ElMessage.success(row.isMock === 1 ? 'Mock 已开启' : 'Mock 已关闭')
  })
  .catch(error => {
    console.error('更新 Mock 状态失败:', error)
    ElMessage.error('操作失败，请稍后重试')
    // 恢复状态
    row.isMock = row.isMock === 1 ? 0 : 1
  })
}

// 退出登录 - 由 SystemHeader 组件处理

// 项目切换处理 (由 SystemHeader 组件触发)
const handleProjectChange = (projectCode) => {
  console.log('物理接口页面接收到项目切换事件:', projectCode)
  currentProjectCode.value = projectCode
  // 重新加载当前页面的数据
  loadData()
}



// 加载数据
const loadData = () => {
  // 检查是否有选中的项目
  if (!currentProjectCode.value) {
    ElMessage.warning('请先选择项目')
    return
  }
  
  loading.value = true
  
  console.log('开始加载数据，项目编码:', currentProjectCode.value)
  console.log('请求参数:', {
    projectCode: currentProjectCode.value,
    physicalCode: searchForm.physicalCode,
    apiName: searchForm.apiName,
    protocolType: searchForm.protocolType,
    currentPage: pagination.currentPage,
    pageSize: pagination.pageSize
  })
  
  request.get('/physical-api/list', {
    params: {
      projectCode: currentProjectCode.value,
      physicalCode: searchForm.physicalCode,
      apiName: searchForm.apiName,
      protocolType: searchForm.protocolType,
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize
    }
  })
  .then(response => {
    console.log('加载成功，响应数据:', response)
    // response 已经是解包后的数据 {list: [...], total: ...}
    tableData.value = response.list || []
    pagination.total = response.total || 0
    console.log('表格数据:', tableData.value.length, '条记录')
  })
  .catch(error => {
    console.error('加载数据失败:', error)
    console.error('错误详情:', error.response)
    // 错误已由拦截器处理
  })
  .finally(() => {
    loading.value = false
  })
}

// 搜索
const handleSearch = () => {
  pagination.currentPage = 1
  loadData()
}

// 重置
const handleReset = () => {
  searchForm.physicalCode = ''
  searchForm.apiName = ''
  searchForm.protocolType = ''
  pagination.currentPage = 1
  loadData()
}

// 新增
const handleAdd = () => {
  isEdit.value = false
  Object.assign(formData, {
    physicalCode: '',
    apiName: '',
    protocolType: '',
    requestUrl: '',
    httpContentType: '',
    targetIp: '',
    targetPort: null,
    tcpCharset: 'UTF-8',
    tcpLengthFieldLength: 2,
    tcpLengthCalcType: '',
    customClassName: '',
    connectTimeoutMs: 3000,
    readTimeoutMs: 5000,
    requestTemplate: '',
    isMock: 0,
    mockResponse: '',
    serviceName: '',
    servicePath: '',
    registryType: '',
    registryUrl: '',
    nacosNamespace: '',
    nacosGroup: '',
    dubboInterface: '',
    dubboMethod: '',
    dubboVersion: '',
    dubboGroup: '',
    dubboParamTypes: ''
  })
  dialogVisible.value = true
}

// 编辑
const handleEdit = (row) => {
  isEdit.value = true
  
  console.log('编辑物理接口，原始数据:', row)
  console.log('协议类型:', row.protocolType, '类型:', typeof row.protocolType)
  
  // 先关闭对话框，确保表单重置
  dialogVisible.value = false
  
  // 使用 nextTick 确保 DOM 更新后再赋值
  nextTick(() => {
    // 逐个字段赋值，确保数据干净无残留
    formData.id = row.id || undefined
    formData.projectCode = row.projectCode || ''
    formData.physicalCode = row.physicalCode || ''
    formData.apiName = row.apiName || ''
    formData.protocolType = row.protocolType || ''
    formData.requestUrl = row.protocolType === 'HTTP' ? (row.requestUrl || '') : ''
    formData.httpContentType = row.httpContentType || ''
    formData.targetIp = row.protocolType === 'TCP' ? (row.targetIp || '') : ''
    formData.targetPort = row.protocolType === 'TCP' ? (row.targetPort || null) : null
    formData.tcpCharset = row.tcpCharset || 'UTF-8'
    formData.tcpLengthFieldLength = row.tcpLengthFieldLength || 2
    formData.tcpLengthCalcType = row.tcpLengthCalcType || ''
    formData.customClassName = row.protocolType === 'CUSTOM' ? (row.customClassName || '') : ''
    formData.connectTimeoutMs = row.connectTimeoutMs || 3000
    formData.readTimeoutMs = row.readTimeoutMs || 5000
    formData.requestTemplate = row.requestTemplate || ''
    formData.isMock = row.isMock !== undefined ? row.isMock : 0
    formData.mockResponse = row.mockResponse || ''
    // OpenFeign 和 Dubbo 字段
    formData.serviceName = row.protocolType === 'OpenFeign' ? (row.serviceName || '') : ''
    formData.servicePath = row.protocolType === 'OpenFeign' ? (row.servicePath || '') : ''
    formData.registryType = row.registryType || ''
    formData.registryUrl = row.registryUrl || ''
    formData.nacosNamespace = row.nacosNamespace || ''
    formData.nacosGroup = row.nacosGroup || ''
    formData.dubboInterface = row.protocolType === 'Dubbo' ? (row.dubboInterface || '') : ''
    formData.dubboMethod = row.protocolType === 'Dubbo' ? (row.dubboMethod || '') : ''
    formData.dubboVersion = row.protocolType === 'Dubbo' ? (row.dubboVersion || '') : ''
    formData.dubboGroup = row.protocolType === 'Dubbo' ? (row.dubboGroup || '') : ''
    formData.dubboParamTypes = row.protocolType === 'Dubbo' ? (row.dubboParamTypes || '') : ''
    
    console.log('赋值后的 formData.protocolType:', formData.protocolType, '类型:', typeof formData.protocolType)
    
    // 再次使用 nextTick 确保响应式更新完成后再打开对话框
    nextTick(() => {
      dialogVisible.value = true
    })
  })
}

// 删除
const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定要删除物理接口 "${row.apiName}" 吗？`,
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    request.delete(`/physical-api/${row.id}`)
      .then(response => {
        // response 已经是解包后的数据
        ElMessage.success('删除成功')
        loadData()
      })
      .catch(error => {
        console.error('删除失败:', error)
        ElMessage.error('删除失败，请稍后重试')
      })
  }).catch(() => {
    ElMessage.info('已取消删除')
  })
}

// 协议类型变更联动
const handleProtocolChange = (value) => {
  // 清空相关字段，避免脏数据
  if (value !== 'HTTP') {
    formData.requestUrl = ''
    formData.httpContentType = ''
  }
  if (value !== 'TCP') {
    formData.targetIp = ''
    formData.targetPort = null
    formData.tcpCharset = 'UTF-8'
    formData.tcpLengthFieldLength = 2
    formData.tcpLengthCalcType = ''
  }
  if (value !== 'CUSTOM') {
    formData.customClassName = ''
  }
  if (value !== 'OpenFeign') {
    formData.serviceName = ''
    formData.servicePath = ''
    formData.registryType = ''
    formData.registryUrl = ''
    formData.nacosNamespace = ''
    formData.nacosGroup = ''
  }
  if (value !== 'Dubbo') {
    formData.dubboInterface = ''
    formData.dubboMethod = ''
    formData.dubboVersion = ''
    formData.dubboGroup = ''
    formData.dubboParamTypes = ''
    // 如果是从 OpenFeign 切换到 Dubbo，保留注册中心信息
    if (value === 'OpenFeign') {
      // 不需要清空
    } else {
      formData.registryType = ''
      formData.registryUrl = ''
      formData.nacosNamespace = ''
      formData.nacosGroup = ''
    }
  }
}

// 提交表单
const handleSubmit = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      
      try {
        // 构建请求数据
        const requestData = {
          id: formData.id,
          projectCode: currentProjectCode.value,
          physicalCode: formData.physicalCode,
          apiName: formData.apiName,
          protocolType: formData.protocolType,
          requestUrl: formData.requestUrl,
          httpContentType: formData.httpContentType,
          connectTimeoutMs: formData.connectTimeoutMs,
          readTimeoutMs: formData.readTimeoutMs,
          targetIp: formData.targetIp,
          targetPort: formData.targetPort,
          tcpCharset: formData.tcpCharset,
          tcpLengthFieldLength: formData.tcpLengthFieldLength,
          tcpLengthCalcType: formData.tcpLengthCalcType,
          customClassName: formData.customClassName,
          requestTemplate: formData.requestTemplate,
          isMock: formData.isMock,
          mockResponse: formData.mockResponse,
          // OpenFeign 和 DUBBO 相关字段
          serviceName: formData.serviceName,
          servicePath: formData.servicePath,
          registryType: formData.registryType,
          registryUrl: formData.registryUrl,
          nacosNamespace: formData.nacosNamespace,
          nacosGroup: formData.nacosGroup,
          dubboInterface: formData.dubboInterface,
          dubboMethod: formData.dubboMethod,
          dubboVersion: formData.dubboVersion,
          dubboGroup: formData.dubboGroup,
          dubboParamTypes: formData.dubboParamTypes
        }
        
        // 调用后端 API
        const response = await request.post('/physical-api/save', requestData)
        
        // response 已经是解包后的数据
        ElMessage.success(isEdit.value ? '更新成功' : '新增成功')
        dialogVisible.value = false
        loadData()
      } catch (error) {
        console.error('保存失败:', error)
        ElMessage.error(error.message || '保存失败，请稍后重试')
      } finally {
        submitting.value = false
      }
    }
  })
}

// 关闭对话框
const handleDialogClose = () => {
  if (formRef.value) {
    formRef.value.resetFields()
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
  // 优先从 localStorage 获取当前项目编码
  const savedProject = localStorage.getItem('currentProject')
  if (savedProject) {
    try {
      const project = JSON.parse(savedProject)
      currentProjectCode.value = project.code
      console.log('从 localStorage 恢复项目编码:', currentProjectCode.value)
    } catch (e) {
      console.error('解析保存的项目失败:', e)
    }
  }
  
  // 如果 localStorage 没有，尝试从 SystemHeader 组件获取
  if (!currentProjectCode.value && systemHeaderRef.value && systemHeaderRef.value.getCurrentProjectCode) {
    currentProjectCode.value = systemHeaderRef.value.getCurrentProjectCode()
    console.log('从 SystemHeader 组件获取项目编码:', currentProjectCode.value)
  }
  
  loadData()
})
</script>

<style scoped>
.physical-api-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
}

.system-header {
  background: linear-gradient(90deg, #667eea 0%, #764ba2 100%);
  color: white;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.header-left h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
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

.header-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.project-selector {
  cursor: pointer;
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 8px 12px;
  border-radius: 6px;
  transition: all 0.3s;
}

.project-selector:hover {
  background: rgba(255, 255, 255, 0.15);
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-info span {
  font-size: 14px;
}

.main-container {
  flex: 1;
  overflow: hidden;
  display: flex;
}

.content-area {
  background-color: #f0f2f5;
  padding: 0;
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

/* Mock 警告行样式 */
:deep(.mock-warning-row) {
  background-color: #fff7e6 !important;
}

:deep(.mock-warning-row:hover td) {
  background-color: #ffe4c4 !important;
}

.form-tip {
  color: #f56c6c;
  font-size: 12px;
  line-height: 1.5;
  margin-top: 8px;
}
</style>



