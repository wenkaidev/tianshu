<template>
  <div class="interface-orchestration-container">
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
              <span style="font-size: 18px; font-weight: bold;">接口编排管理</span>
            </div>
          </template>

          <!-- 搜索区 -->
          <el-form :inline="true" :model="searchForm" class="search-form">
            <el-form-item label="逻辑 CODE">
              <el-input v-model="searchForm.logicalCode" placeholder="请输入逻辑 CODE" clearable style="width: 200px" />
            </el-form-item>
            <el-form-item label="入口名称">
              <el-input v-model="searchForm.apiName" placeholder="请输入入口名称" clearable style="width: 200px" />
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

          <!-- 数据表格 -->
          <el-table :data="tableData" v-loading="loading" stripe border style="width: 100%">
            <el-table-column prop="logicalCode" label="逻辑 CODE" min-width="200" />
            <el-table-column prop="apiName" label="入口名称" min-width="200" />
            <el-table-column prop="isMock" label="是否 Mock" width="120" align="center">
              <template #default="{ row }">
                <el-switch v-model="row.isMock" disabled :active-value="1" :inactive-value="0" />
              </template>
            </el-table-column>
            <el-table-column prop="isAsync" label="是否异步" width="120" align="center">
              <template #default="{ row }">
                <el-switch v-model="row.isAsync" disabled :active-value="1" :inactive-value="0" />
              </template>
            </el-table-column>
            <el-table-column prop="isRetry" label="是否重试" width="120" align="center">
              <template #default="{ row }">
                <el-switch v-model="row.isRetry" disabled :active-value="1" :inactive-value="0" />
              </template>
            </el-table-column>
            <el-table-column prop="targetCount" label="绑定目标数" width="120" align="center">
              <template #default="{ row }">
                <el-badge :value="row.targetCount || 0" type="primary" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" size="small" @click="handleEdit(row)">编辑编排</el-button>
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

    <!-- 编辑编排抽屉 (全屏) -->
    <el-drawer v-model="drawerVisible" title="接口编排配置" size="95%" direction="rtl">
      <div class="drawer-content">
        <!-- 区块一：网关入口基础配置 -->
        <div class="config-section">
          <div class="section-title">
            <el-icon><setting /></el-icon>
            网关入口基础配置
          </div>
          <el-form :model="formData" label-width="140px" class="base-form">
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="逻辑入口 CODE" required>
                  <el-input v-model="formData.logicalCode" placeholder="请输入逻辑接口 CODE（全局唯一）" :disabled="isEdit" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="入口名称" required>
                  <el-input v-model="formData.apiName" placeholder="请输入入口名称" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="逻辑层 Mock 开关">
                  <el-switch v-model="formData.isMock" @change="handleMockChange" :active-value="1" :inactive-value="0" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="是否异步执行">
                  <el-switch v-model="formData.isAsync" @change="handleAsyncChange" :active-value="1" :inactive-value="0" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="是否开启重试">
                  <el-switch v-model="formData.isRetry" @change="handleRetryChange" :active-value="1" :inactive-value="0" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="最大重试次数" v-if="formData.isRetry === 1">
                  <el-input-number v-model="formData.maxRetryCount" :min="1" :max="10" placeholder="请输入重试次数" />
                </el-form-item>
              </el-col>
            </el-row>
            <!-- Mock 响应编辑器 -->
            <el-form-item v-if="formData.isMock" label="Mock 响应报文" required>
              <el-input
                v-model="formData.mockResponse"
                type="textarea"
                :rows="8"
                placeholder='请输入 JSON 格式的 Mock 响应，例如：{"code": "0000", "message": "success", "data": {}}'
              />
            </el-form-item>
          </el-form>
        </div>

        <!-- 区块二：物理目标与策略编排 -->
        <div class="config-section">
          <div class="section-title">
            <el-icon><connection /></el-icon>
            物理目标与策略编排
          </div>
          
          <!-- 添加目标按钮 -->
          <div class="add-target-bar">
            <el-button type="primary" @click="showAddTargetDialog">
              <el-icon><plus /></el-icon>
              添加物理转发目标
            </el-button>
          </div>

          <!-- 折叠面板列表 -->
          <el-collapse v-model="activeCollapse" accordion class="target-collapse">
            <el-collapse-item
              v-for="(target, index) in formData.targets"
              :key="target.id"
              :name="target.id"
            >
              <template #title>
                <div class="collapse-header">
                  <el-tag type="success">{{ target.physicalCode }}</el-tag>
                  <span style="margin-left: 10px;">{{ target.apiName }}</span>
                  <el-tag type="info" size="small" style="margin-left: 10px;">
                    优先级：{{ target.priority }}
                  </el-tag>
                  <el-button 
                    link 
                    type="primary" 
                    size="small" 
                    @click.stop="moveTargetUp(index)"
                    :disabled="index === 0"
                  >
                    <el-icon><top /></el-icon>
                  </el-button>
                  <el-button 
                    link 
                    type="primary" 
                    size="small" 
                    @click.stop="moveTargetDown(index)"
                    :disabled="index === formData.targets.length - 1"
                  >
                    <el-icon><bottom /></el-icon>
                  </el-button>
                  <el-icon
                    class="delete-btn"
                    @click.stop="removeTarget(index)"
                  >
                    <delete />
                  </el-icon>
                </div>
              </template>

              <!-- 折叠面板内容 -->
              <div class="collapse-content">
                <el-form label-width="140px">
                  <!-- 区块 1：规则基础与目标 -->
                  <el-divider content-position="left">规则基础配置</el-divider>
                  <el-row :gutter="20">
                    <el-col :span="12">
                      <el-form-item label="规则名称" required>
                        <el-input v-model="target.mappingName" placeholder="如：微信支付 - 大额 VIP 通道" />
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="规则标识" required>
                        <el-input v-model="target.mappingCode" placeholder="如：RULE_WX_VIP" />
                      </el-form-item>
                    </el-col>
                  </el-row>
                  <el-row :gutter="20">
                    <el-col :span="12">
                      <el-form-item label="目标物理接口" required>
                        <el-input v-model="target.physicalCode" disabled />
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="规则状态">
                        <el-switch v-model="target.status" :active-value="1" :inactive-value="0" />
                      </el-form-item>
                    </el-col>
                  </el-row>
                  <el-form-item label="优先级">
                    <el-input-number v-model="target.priority" :min="1" :max="999" />
                  </el-form-item>
                  
                  <!-- 物理接口信息提示 -->
                  <el-alert
                    type="info"
                    :closable="false"
                    show-icon
                    style="margin-bottom: 15px;"
                  >
                    <template #default>
                      <strong>物理接口信息：</strong>
                      <span v-if="target.protocolType === 'HTTP'">
                        {{ target.protocolType }} | {{ target.requestUrl || '未配置 URL' }}
                      </span>
                      <span v-else-if="target.protocolType === 'TCP'">
                        {{ target.protocolType }} | {{ target.targetIp || '?' }}:{{ target.targetPort || '?' }}
                      </span>
                      <span v-else-if="target.protocolType === 'CUSTOM'">
                        {{ target.protocolType }} | {{ target.customClassName || '未配置类名' }}
                      </span>
                      <span v-else>
                        {{ target.protocolType || '未知协议' }}
                      </span>
                    </template>
                  </el-alert>
                  
                  <!-- 区块 2：路由匹配条件 -->
                  <el-divider content-position="left">路由匹配条件</el-divider>
                  <el-form-item label="路由条件 Groovy">
                    <el-input
                      v-model="target.routeConditionScript"
                      placeholder="输入 Groovy 表达式，返回 true 则命中。留空代表无条件兜底执行。"
                      :rows="3"
                      type="textarea"
                    />
                    <div style="color: #999; font-size: 12px; margin-top: 5px;">
                      示例：return data.amount > 10000 && data.userType == 'VIP'
                    </div>
                  </el-form-item>

                  <!-- 执行策略链 -->
                  <el-form-item label="执行策略链">
                    <div class="strategy-chain">
                      <div class="strategy-toolbar">
                        <el-button type="primary" size="small" @click="showAddStrategyDialog(target)">
                          <el-icon><plus /></el-icon>
                          绑定加工策略
                        </el-button>
                      </div>

                      <!-- 策略表格 -->
                      <el-table :data="target.strategies" border style="margin-top: 10px; width: 100%">
                        <el-table-column prop="strategyName" label="策略名称" min-width="180" />
                        <el-table-column prop="strategyType" label="类型" width="120" align="center">
                          <template #default="{ row }">
                            <el-tag :type="getStrategyTypeTagType(row.strategyType)" size="small">
                              {{ getStrategyTypeLabel(row.strategyType) }}
                            </el-tag>
                          </template>
                        </el-table-column>
                        <el-table-column label="操作" width="220" align="center">
                          <template #default="{ row, $index }">
                            <el-button link type="primary" size="small" @click="moveStrategyUp(target, $index)">
                              <el-icon><top /></el-icon>
                            </el-button>
                            <el-button link type="primary" size="small" @click="moveStrategyDown(target, $index)">
                              <el-icon><bottom /></el-icon>
                            </el-button>
                            <el-button link type="warning" size="small" @click="configStrategyParams(row)">
                              配置参数
                            </el-button>
                            <el-button link type="danger" size="small" @click="removeStrategy(target, $index)">
                              <el-icon><delete /></el-icon>
                            </el-button>
                          </template>
                        </el-table-column>
                      </el-table>
                    </div>
                  </el-form-item>

                  <!-- 响应报文模板 -->
                  <el-form-item label="响应报文模板">
                    <el-input
                      v-model="target.responseTemplate"
                      type="textarea"
                      :rows="6"
                      placeholder="支持 FreeMarker / ${} 语法，用于格式化最终返回给内部业务的报文"
                    />
                  </el-form-item>
                </el-form>
              </div>
            </el-collapse-item>
          </el-collapse>

          <!-- 空状态提示 -->
          <el-empty v-if="formData.targets.length === 0" description="暂无物理转发目标，请点击上方按钮添加" />
        </div>
      </div>

      <!-- 底部固定按钮 -->
      <template #footer>
        <div class="drawer-footer">
          <el-button @click="drawerVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">
            提交发布
          </el-button>
        </div>
      </template>
    </el-drawer>

    <!-- 选择物理接口对话框 -->
    <el-dialog v-model="selectTargetDialogVisible" title="选择物理接口" width="700px" top="10vh" @close="clearPhysicalApiSelection">
      <!-- 搜索区 -->
      <el-form :inline="true" style="margin-bottom: 15px;">
        <el-form-item label="关键字">
          <el-input
            v-model="physicalSearchForm.keyword"
            placeholder="输入接口名称或 CODE 搜索"
            clearable
            style="width: 200px"
            @keyup.enter="loadPhysicalApisForSelect"
          />
        </el-form-item>
        <el-form-item label="协议类型">
          <el-select v-model="physicalSearchForm.protocolType" placeholder="全部类型" clearable style="width: 150px">
            <el-option label="HTTP" value="HTTP" />
            <el-option label="TCP" value="TCP" />
            <el-option label="CUSTOM" value="CUSTOM" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadPhysicalApisForSelect">
            <el-icon><search /></el-icon>
            搜索
          </el-button>
          <el-button @click="resetPhysicalSearch">
            <el-icon><refresh /></el-icon>
            重置
          </el-button>
        </el-form-item>
      </el-form>

      <!-- 物理接口列表 -->
      <el-table
        :data="availablePhysicalApis"
        v-loading="loadingPhysicalApis"
        stripe
        border
        row-key="id"
        style="width: 100%; max-height: 400px; overflow-y: auto;"
        @selection-change="handleSelectionChange"
      >
        <el-table-column 
          type="selection" 
          width="55" 
          :reserve-selection="false"
          :selectable="(row) => !row.disabled"
        />
        <el-table-column prop="physicalCode" label="物理 CODE" min-width="150" />
        <el-table-column prop="apiName" label="接口名称" min-width="180" />
        <el-table-column prop="protocolType" label="协议类型" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getProtocolTagType(row.protocolType)" size="small">
              {{ row.protocolType }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="连接信息" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.protocolType === 'HTTP'">{{ row.requestUrl || '-' }}</span>
            <span v-else-if="row.protocolType === 'TCP'">{{ row.targetIp }}:{{ row.targetPort || '-' }}</span>
            <span v-else-if="row.protocolType === 'CUSTOM'">{{ row.customClassName || '-' }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination" style="margin-top: 15px;">
        <el-pagination
          v-model:current-page="physicalPagination.currentPage"
          v-model:page-size="physicalPagination.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="physicalPagination.total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="loadPhysicalApisForSelect"
          @current-change="loadPhysicalApisForSelect"
        />
      </div>

      <template #footer>
        <el-button @click="selectTargetDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmAddTarget">确定</el-button>
      </template>
    </el-dialog>

    <!-- 策略参数配置对话框 -->
    <el-dialog v-model="strategyParamsDialogVisible" title="配置策略参数" width="500px">
      <el-form :model="currentStrategyParams" label-width="120px">
        <el-form-item label="动态参数 JSON">
          <el-input
            v-model="currentStrategyParams.paramJson"
            type="textarea"
            :rows="8"
            placeholder='请输入 JSON 对象，例如：{"timeout": 5000, "retry": 3}'
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="strategyParamsDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveStrategyParams">保存</el-button>
      </template>
    </el-dialog>

    <!-- 选择策略对话框（带搜索） -->
    <el-dialog v-model="selectStrategyDialogVisible" title="选择加工策略" width="700px" top="10vh">
      <!-- 搜索区 -->
      <el-form :inline="true" style="margin-bottom: 15px;">
        <el-form-item label="关键字">
          <el-input
            v-model="strategySearchForm.keyword"
            placeholder="输入策略名称或 CODE 搜索"
            clearable
            style="width: 200px"
            @keyup.enter="loadStrategies"
          />
        </el-form-item>
        <el-form-item label="策略类型">
          <el-select v-model="strategySearchForm.strategyType" placeholder="全部类型" clearable style="width: 150px">
            <el-option label="前置处理" value="PRE" />
            <el-option label="后置处理" value="POST" />
            <el-option label="路由条件" value="ROUTE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadStrategies">
            <el-icon><search /></el-icon>
            搜索
          </el-button>
          <el-button @click="resetStrategySearch">
            <el-icon><refresh /></el-icon>
            重置
          </el-button>
        </el-form-item>
      </el-form>

      <!-- 策略列表 -->
      <el-table
        :data="availableStrategies"
        v-loading="loadingStrategies"
        stripe
        border
        style="width: 100%; max-height: 400px; overflow-y: auto;"
        @selection-change="handleStrategySelectionChange"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column prop="strategyCode" label="策略 CODE" min-width="150" />
        <el-table-column prop="strategyName" label="策略名称" min-width="180" />
        <el-table-column prop="strategyType" label="类型" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getStrategyTypeTagType(row.strategyType)" size="small">
              {{ getStrategyTypeLabel(row.strategyType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
      </el-table>

      <!-- 分页 -->
      <div class="pagination" style="margin-top: 15px;">
        <el-pagination
          v-model:current-page="strategyPagination.currentPage"
          v-model:page-size="strategyPagination.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="strategyPagination.total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="loadStrategies"
          @current-change="loadStrategies"
        />
      </div>

      <template #footer>
        <el-button @click="selectStrategyDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmAddStrategy">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus, Setting, Connection, Document, Top, Bottom, Delete, Folder, ArrowDown, Check } from '@element-plus/icons-vue'
import axios from 'axios'
import SystemHeader from '@/components/SystemHeader.vue'
import SidebarMenu from '@/components/SidebarMenu.vue'


const loading = ref(false)
const drawerVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const activeCollapse = ref('')
const selectTargetDialogVisible = ref(false)
const loadingPhysicalApis = ref(false)
const strategyParamsDialogVisible = ref(false)
const selectStrategyDialogVisible = ref(false)
const loadingStrategies = ref(false)

// 当前用户信息
const currentUser = ref({ username: 'admin' })

// 搜索表单
const searchForm = reactive({
  logicalCode: '',
  apiName: ''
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
  id: null,
  logicalCode: '',
  apiName: '',
  isRetry: false,
  isMock: false,
  mockResponse: '',
  targets: []
})

// 可用策略列表
const availableStrategies = ref([
  { strategyCode: 'LOG_STRATEGY', strategyName: '日志记录策略', strategyType: 'PRE' },
  { strategyCode: 'AUTH_STRATEGY', strategyName: '认证鉴权策略', strategyType: 'PRE' },
  { strategyCode: 'RATE_LIMIT_STRATEGY', strategyName: '限流熔断策略', strategyType: 'ROUTE' },
  { strategyCode: 'TRANSFORM_STRATEGY', strategyName: '报文转换策略', strategyType: 'POST' },
  { strategyCode: 'CACHE_STRATEGY', strategyName: '缓存加速策略', strategyType: 'POST' }
])

// 可用物理接口列表
const availablePhysicalApis = ref([])

// 选中的物理接口
const selectedPhysicalApi = ref(null)

// 当前编辑的策略
const currentEditingStrategy = ref(null)

// 当前编辑的目标（用于添加策略）
const currentEditingTarget = ref(null)

// 选中的策略
const selectedStrategies = ref([])

// 策略参数
const currentStrategyParams = reactive({
  paramJson: ''
})

// 策略搜索表单
const strategySearchForm = reactive({
  keyword: '',
  strategyType: ''
})

// 策略分页
const strategyPagination = reactive({
  currentPage: 1,
  pageSize: 20,
  total: 0
})

// 物理接口搜索表单
const physicalSearchForm = reactive({
  keyword: '',
  protocolType: ''
})

// 物理接口分页
const physicalPagination = reactive({
  currentPage: 1,
  pageSize: 20,
  total: 0
})

// 获取策略类型标签
const getStrategyTypeLabel = (type) => {
  const labels = {
    PRE: '前置处理',
    POST: '后置处理',
    ROUTE: '路由条件'
  }
  return labels[type] || type
}

const getStrategyTypeTagType = (type) => {
  const types = {
    PRE: 'warning',
    POST: 'success',
    ROUTE: 'info'
  }
  return types[type] || 'info'
}

const getProtocolTagType = (protocol) => {
  const types = {
    HTTP: 'success',
    TCP: 'warning',
    CUSTOM: 'info'
  }
  return types[protocol] || 'info'
}

// 处理项目命令
const handleProjectCommand = (command) => {
  if (command === 'add-project') {
    ElMessage.info('新增项目功能开发中...')
  } else {
    ElMessage.success('已切换项目')
  }
}

// 退出登录 - 由 SystemHeader 组件处理

// 项目切换处理 (由 SystemHeader 组件触发)
const handleProjectChange = (projectCode) => {
  console.log('切换到项目:', projectCode)
}

// 获取项目编码（从 localStorage）
const getProjectCode = () => {
  const currentProject = localStorage.getItem('currentProject')
  if (currentProject) {
    try {
      const project = JSON.parse(currentProject)
      return project.code || 'DEFAULT_PROJECT'
    } catch (e) {
      console.error('解析项目信息失败:', e)
      return 'DEFAULT_PROJECT'
    }
  }
  return 'DEFAULT_PROJECT'
}

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const params = {
      projectCode: getProjectCode(),
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize
    }
    
    if (searchForm.logicalCode) params.logicalCode = searchForm.logicalCode
    if (searchForm.apiName) params.apiName = searchForm.apiName
    
    console.log('请求参数:', params)
    
    const response = await axios.get('/api/logical-api/list', { params })
    
    console.log('响应数据:', response.data)
    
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
    ElMessage.error('查询失败，请稍后重试')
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
  searchForm.logicalCode = ''
  searchForm.apiName = ''
  pagination.currentPage = 1
  loadData()
}

// 新增
const handleAdd = () => {
  isEdit.value = false
  Object.assign(formData, {
    id: null,
    projectCode: getProjectCode(),
    logicalCode: '',
    apiName: '',
    description: '',
    isAsync: 0,
    isRetry: 0,
    maxRetryCount: 0,
    isMock: 0,
    mockResponse: '',
    status: 1,
    targets: []
  })
  drawerVisible.value = true
}

// 编辑
const handleEdit = async (row) => {
  isEdit.value = true
  
  try {
    // 查询详情
    const response = await axios.get(`/api/logical-api/detail/${row.id}`)
    if (response.data.code === 200) {
      const detail = response.data.data
      const api = detail.api
      const targets = detail.targets || []
      
      Object.assign(formData, {
        id: api.id,
        projectCode: api.projectCode,
        logicalCode: api.logicalCode,
        apiName: api.apiName,
        description: api.description || '',
        isAsync: api.isAsync || 0,
        isRetry: api.isRetry || 0,
        maxRetryCount: api.maxRetryCount || 0,
        isMock: api.isMock || 0,
        mockResponse: api.mockResponse || '',
        status: api.status !== undefined ? api.status : 1,
        targets: targets.map(t => {
          let strategies = []
          if (t.strategyChainJson) {
            try {
              strategies = JSON.parse(t.strategyChainJson)
            } catch (e) {
              console.error('解析策略链 JSON 失败:', e)
            }
          }
          return {
            ...t,
            id: 'target_' + t.id,
            strategies: strategies
          }
        })
      })
      drawerVisible.value = true
    } else {
      ElMessage.error('获取详情失败')
    }
  } catch (error) {
    console.error('获取详情失败:', error)
    ElMessage.error('获取详情失败')
  }
}

// Mock 开关变化
const handleMockChange = (val) => {
  if (val) {
    ElMessage.info('开启 Mock 后，将直接返回预设的响应报文')
  }
}

// 异步执行开关变化
const handleAsyncChange = (val) => {
  if (val) {
    ElMessage.info('开启异步执行后，网关将立即返回接收成功，不等待后端响应')
  }
}

// 重试开关变化
const handleRetryChange = (val) => {
  if (val) {
    ElMessage.info('开启重试后，请求失败时会自动重试指定次数')
  }
}

// 显示添加目标对话框
const showAddTargetDialog = async () => {
  loadingPhysicalApis.value = true
  physicalSearchForm.keyword = ''
  physicalSearchForm.protocolType = ''
  physicalPagination.currentPage = 1
  selectedPhysicalApi.value = null
  await loadPhysicalApisForSelect()
  selectTargetDialogVisible.value = true
}

// 加载物理接口列表（用于选择）
const loadPhysicalApisForSelect = async () => {
  loadingPhysicalApis.value = true
  try {
    const params = {
      projectCode: getProjectCode(),
      currentPage: physicalPagination.currentPage,
      pageSize: physicalPagination.pageSize
    }
    
    if (physicalSearchForm.keyword) {
      params.physicalCode = physicalSearchForm.keyword
      params.apiName = physicalSearchForm.keyword
    }
    if (physicalSearchForm.protocolType) {
      params.protocolType = physicalSearchForm.protocolType
    }
    
    console.log('加载物理接口，参数:', params)
    
    const response = await axios.get('/api/physical-api/list', { params })
    
    if (response.data.code === 200) {
      // 过滤已选择的接口
      const selectedCodes = new Set(formData.targets.map(t => t.physicalCode))
      availablePhysicalApis.value = (response.data.data.list || []).map(api => ({
        ...api,
        disabled: selectedCodes.has(api.physicalCode)
      }))
      physicalPagination.total = response.data.data.total || 0
    } else {
      availablePhysicalApis.value = []
      physicalPagination.total = 0
    }
  } catch (error) {
    console.error('加载物理接口失败:', error)
    availablePhysicalApis.value = []
    physicalPagination.total = 0
  } finally {
    loadingPhysicalApis.value = false
  }
}

// 重置物理接口搜索
const resetPhysicalSearch = () => {
  physicalSearchForm.keyword = ''
  physicalSearchForm.protocolType = ''
  physicalPagination.currentPage = 1
  loadPhysicalApisForSelect()
}

// 显示添加策略对话框
const showAddStrategyDialog = async (target) => {
  currentEditingTarget.value = target
  selectedStrategies.value = []
  strategySearchForm.keyword = ''
  strategySearchForm.strategyType = ''
  strategyPagination.currentPage = 1
  await loadStrategies()
  selectStrategyDialogVisible.value = true
}

// 加载策略列表
const loadStrategies = async () => {
  loadingStrategies.value = true
  try {
    const params = {
      projectCode: getProjectCode(),
      currentPage: strategyPagination.currentPage,
      pageSize: strategyPagination.pageSize
    }
    
    if (strategySearchForm.keyword) {
      params.keyword = strategySearchForm.keyword
    }
    if (strategySearchForm.strategyType) {
      params.strategyType = strategySearchForm.strategyType
    }
    
    console.log('加载策略，参数:', params)
    
    const response = await axios.get('/api/strategy-template/select-list', { params })
    
    if (response.data.code === 200) {
      availableStrategies.value = response.data.data.list || []
      strategyPagination.total = response.data.data.total || 0
    } else {
      availableStrategies.value = []
      strategyPagination.total = 0
    }
  } catch (error) {
    console.error('加载策略失败:', error)
    availableStrategies.value = []
    strategyPagination.total = 0
  } finally {
    loadingStrategies.value = false
  }
}

// 重置策略搜索
const resetStrategySearch = () => {
  strategySearchForm.keyword = ''
  strategySearchForm.strategyType = ''
  strategyPagination.currentPage = 1
  loadStrategies()
}

// 策略选择变化
const handleStrategySelectionChange = (selection) => {
  selectedStrategies.value = selection
}

// 确认添加策略
const confirmAddStrategy = () => {
  if (selectedStrategies.value.length === 0) {
    ElMessage.warning('请至少选择一个策略')
    return
  }
  
  if (!currentEditingTarget.value) {
    ElMessage.error('系统错误：未找到当前编辑的目标')
    return
  }
  
  // 将选中的策略添加到目标中
  selectedStrategies.value.forEach(strategy => {
    currentEditingTarget.value.strategies.push({
      strategyCode: strategy.strategyCode,
      strategyName: strategy.strategyName,
      strategyType: strategy.strategyType,
      description: strategy.description,
      params: {}
    })
  })
  
  selectStrategyDialogVisible.value = false
  ElMessage.success(`已添加 ${selectedStrategies.value.length} 个策略`)
}

// 选择物理接口
const handleSelectionChange = (selection) => {
  selectedPhysicalApi.value = selection
}

// 确认添加目标
const confirmAddTarget = () => {
  if (!selectedPhysicalApi.value || selectedPhysicalApi.value.length === 0) {
    ElMessage.warning('请至少选择一个物理接口')
    return
  }
  
  // 批量添加选中的物理接口
  selectedPhysicalApi.value.forEach((physicalApi) => {
    // 生成映射 CODE
    const mappingCode = `MAPPING_${physicalApi.physicalCode}_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`
    
    const newTarget = {
      id: 'target_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9),
      mappingCode: mappingCode,
      mappingName: `${physicalApi.apiName}映射`,
      physicalCode: physicalApi.physicalCode,
      apiName: physicalApi.apiName,
      protocolType: physicalApi.protocolType,
      requestUrl: physicalApi.requestUrl, // HTTP URL
      targetIp: physicalApi.targetIp, // TCP IP
      targetPort: physicalApi.targetPort, // TCP Port
      customClassName: physicalApi.customClassName, // CUSTOM 类名
      routeConditionScript: '',
      priority: formData.targets.length + 1,
      strategies: [],
      responseTemplate: '',
      status: 1
    }
    
    formData.targets.push(newTarget)
  })
  
  activeCollapse.value = formData.targets[formData.targets.length - 1].id
  selectTargetDialogVisible.value = false
  ElMessage.success(`已添加 ${selectedPhysicalApi.value.length} 个物理转发目标`)
}

// 清空物理接口选择
const clearPhysicalApiSelection = () => {
  selectedPhysicalApi.value = []
}

// 删除目标
const removeTarget = (index) => {
  ElMessageBox.confirm('确定要删除此物理转发目标吗？', '提示', {
    type: 'warning'
  }).then(() => {
    formData.targets.splice(index, 1)
    ElMessage.success('删除成功')
  }).catch(() => {})
}

// 上移目标（调整优先级）
const moveTargetUp = (index) => {
  if (index === 0) return
  const temp = formData.targets[index - 1]
  formData.targets[index - 1] = formData.targets[index]
  formData.targets[index] = temp
  // 重新计算优先级
  formData.targets.forEach((target, i) => {
    target.priority = formData.targets.length - i
  })
}

// 下移目标（调整优先级）
const moveTargetDown = (index) => {
  if (index === formData.targets.length - 1) return
  const temp = formData.targets[index + 1]
  formData.targets[index + 1] = formData.targets[index]
  formData.targets[index] = temp
  // 重新计算优先级
  formData.targets.forEach((target, i) => {
    target.priority = formData.targets.length - i
  })
}

// 上移策略
const moveStrategyUp = (target, index) => {
  if (index === 0) {
    ElMessage.warning('已经到顶了')
    return
  }
  const temp = target.strategies[index - 1]
  target.strategies[index - 1] = target.strategies[index]
  target.strategies[index] = temp
}

// 下移策略
const moveStrategyDown = (target, index) => {
  if (index === target.strategies.length - 1) {
    ElMessage.warning('已经到底了')
    return
  }
  const temp = target.strategies[index + 1]
  target.strategies[index + 1] = target.strategies[index]
  target.strategies[index] = temp
}

// 配置策略参数
const configStrategyParams = (strategy) => {
  currentEditingStrategy.value = strategy
  currentStrategyParams.paramJson = strategy.params ? JSON.stringify(strategy.params) : ''
  strategyParamsDialogVisible.value = true
}

// 保存策略参数
const saveStrategyParams = () => {
  try {
    const params = JSON.parse(currentStrategyParams.paramJson || '{}')
    if (currentEditingStrategy.value) {
      currentEditingStrategy.value.params = params
    }
    strategyParamsDialogVisible.value = false
    ElMessage.success('参数保存成功')
  } catch (e) {
    ElMessage.error('JSON 格式不正确，请检查')
  }
}

// 移除策略
const removeStrategy = (target, index) => {
  ElMessageBox.confirm('确定要移除此策略吗？', '提示', {
    type: 'warning'
  }).then(() => {
    target.strategies.splice(index, 1)
    ElMessage.success('移除成功')
  }).catch(() => {})
}

// 提交发布
const handleSubmit = async () => {
  // 基础信息校验
  if (!formData.logicalCode || !formData.apiName) {
    ElMessage.warning('请填写完整的基础信息')
    return
  }
  
  if (formData.targets.length === 0) {
    ElMessage.warning('请至少添加一个物理转发目标')
    return
  }
  
  // 兜底规则校验
  const hasFallbackRule = formData.targets.some(t => 
    !t.routeConditionScript || t.routeConditionScript.trim() === '' || 
    t.routeConditionScript.includes('return true')
  )
  
  if (!hasFallbackRule && formData.targets.length > 1) {
    const confirm = await ElMessageBox.confirm(
      '检测到所有规则都配置了条件，可能存在请求无法匹配导致网关报错的风险，建议配置一条无条件的兜底规则。是否继续？',
      '警告',
      { confirmButtonText: '继续', cancelButtonText: '取消', type: 'warning' }
    )
    if (!confirm) return
  }
  
  // 参数完整性校验
  for (const target of formData.targets) {
    for (const strategy of target.strategies) {
      if (strategy.params && strategy.params.requiredCount > 0) {
        const filledCount = Object.keys(strategy.params).filter(k => k !== 'requiredCount').length
        if (filledCount < strategy.params.requiredCount) {
          ElMessage.error(`策略 [${strategy.strategyName}] 的必填参数未完善`)
          return
        }
      }
    }
  }
  
  // Mock 响应报文校验
  if (formData.isMock === 1) {
    if (!formData.mockResponse || formData.mockResponse.trim() === '') {
      ElMessage.error('开启 Mock 后必须配置 Mock 响应报文')
      return
    }
    // 验证 JSON 格式
    try {
      JSON.parse(formData.mockResponse)
    } catch (e) {
      ElMessage.error('Mock 响应报文必须是有效的 JSON 格式')
      return
    }
  }
  
  submitting.value = true
  
  try {
    // 组装数据
    const submitData = {
      ...formData,
      targets: formData.targets.map((target, index) => ({
        mappingCode: `MAPPING_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`,
        mappingName: target.mappingName || `${target.physicalCode}映射`,
        physicalCode: target.physicalCode,
        priority: target.priority || (formData.targets.length - index),
        routeConditionScript: target.routeConditionScript || '',
        strategyChainJson: JSON.stringify(target.strategies),
        responseTemplate: target.responseTemplate || '',
        status: target.status !== undefined ? target.status : 1
      }))
    }
    
    console.log('提交数据:', submitData)
    
    const response = await axios.post('/api/logical-api/save', submitData)
    
    if (response.data.code === 200) {
      drawerVisible.value = false
      ElMessage.success('发布成功')
      loadData()
    } else {
      ElMessage.error(response.data.message || '发布失败')
    }
  } catch (error) {
    console.error('发布失败:', error)
    ElMessage.error('发布失败：' + (error.response?.data?.message || error.message))
  } finally {
    submitting.value = false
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
  loadData()
})
</script>

<style scoped>
.interface-orchestration-container {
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
  position: relative;
  z-index: 1;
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

.drawer-content {
  padding: 20px;
  padding-bottom: 80px;
}

.config-section {
  background-color: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  padding: 20px;
  margin-bottom: 20px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: bold;
  color: #303133;
  margin-bottom: 20px;
  padding-bottom: 10px;
  border-bottom: 2px solid #409EFF;
}

.base-form {
  max-width: 800px;
}

.add-target-bar {
  margin-bottom: 20px;
}

.target-collapse {
  border: none;
}

.collapse-header {
  display: flex;
  align-items: center;
  width: 100%;
}

.delete-btn {
  margin-left: auto;
  cursor: pointer;
  color: #f56c6c;
  font-size: 16px;
}

.delete-btn:hover {
  color: #ff4949;
}

.collapse-content {
  padding: 10px 20px;
}

.strategy-chain {
  width: 100%;
}

.strategy-toolbar {
  margin-bottom: 10px;
}

.drawer-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 10px 20px;
  border-top: 1px solid #e4e7ed;
  background-color: #f5f7fa;
}

:deep(.el-drawer__body) {
  padding: 0;
  overflow-y: auto;
}

:deep(.el-collapse-item__header) {
  padding: 15px 20px;
  background-color: #f5f7fa;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  margin-bottom: 10px;
}

:deep(.el-collapse-item__wrap) {
  border: 1px solid #e4e7ed;
  border-top: none;
  border-radius: 0 0 4px 4px;
  background-color: #fafafa;
}
</style>
