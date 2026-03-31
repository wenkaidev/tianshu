<template>
  <div class="strategy-engine-container">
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
              <span>策略引擎管理</span>
              <el-button type="success" @click="handleAdd">
                <el-icon><plus /></el-icon>
                新增策略
              </el-button>
            </div>
          </template>

          <!-- 搜索区 -->
          <el-form :model="searchForm" inline class="search-form">
            <el-form-item label="策略 CODE">
              <el-input
                v-model="searchForm.strategyCode"
                placeholder="请输入策略 CODE"
                clearable
                style="width: 180px"
              />
            </el-form-item>
            <el-form-item label="策略名称">
              <el-input
                v-model="searchForm.strategyName"
                placeholder="请输入策略名称"
                clearable
                style="width: 180px"
              />
            </el-form-item>
            <el-form-item label="策略类型">
              <el-select v-model="searchForm.strategyType" placeholder="请选择" clearable style="width: 140px">
                <el-option label="前置处理 (PRE)" value="PRE" />
                <el-option label="后置处理 (POST)" value="POST" />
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
            </el-form-item>
          </el-form>

          <!-- 表格区 -->
          <el-table
            :data="tableData"
            style="width: 100%"
            v-loading="loading"
            border
          >
            <el-table-column prop="strategyCode" label="策略 CODE" min-width="180" />
            <el-table-column prop="strategyName" label="策略名称" min-width="200" />
            <el-table-column prop="strategyType" label="策略类型" width="120">
              <template #default="{ row }">
                <el-tag :type="row.strategyType === 'PRE' ? 'warning' : 'success'">
                  {{ row.strategyType === 'PRE' ? '前置处理' : '后置处理' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="scriptLanguage" label="脚本语言" width="100">
              <template #default="{ row }">
                <el-tag type="info">{{ row.scriptLanguage }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="description" label="描述" min-width="250" show-overflow-tooltip />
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
      size="900px"
      @close="handleDialogClose"
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="140px"
      >
        <!-- 区块 1: 基础信息 -->
        <el-divider content-position="left">基础信息</el-divider>
        
        <el-form-item label="策略 CODE" prop="strategyCode">
          <el-input
            v-model="formData.strategyCode"
            placeholder="如：WX_MD5_SIGN"
            :disabled="isEdit"
          />
        </el-form-item>

        <el-form-item label="策略名称" prop="strategyName">
          <el-input
            v-model="formData.strategyName"
            placeholder="如：微信 MD5 通用验签"
          />
        </el-form-item>

        <el-form-item label="功能描述" prop="description">
          <el-input
            v-model="formData.description"
            type="textarea"
            :rows="3"
            placeholder="请简要描述此策略的功能"
          />
        </el-form-item>

        <!-- 区块 2: 执行配置 -->
        <el-divider content-position="left">执行配置</el-divider>

        <el-form-item label="策略类型" prop="strategyType">
          <el-radio-group v-model="formData.strategyType">
            <el-radio-button value="PRE">前置处理 (PRE)</el-radio-button>
            <el-radio-button value="POST">后置处理 (POST)</el-radio-button>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="脚本语言" prop="scriptLanguage">
          <el-select v-model="formData.scriptLanguage" disabled style="width: 200px">
            <el-option label="GROOVY" value="GROOVY" />
          </el-select>
          <span style="margin-left: 10px; color: #909399; font-size: 12px;">当前仅支持 Groovy</span>
        </el-form-item>

        <!-- 区块 3: 动态表单模型定义 -->
        <el-divider content-position="left">参数 Schema 定义</el-divider>

        <el-form-item label="参数数据结构" prop="paramSchemaJson">
          <el-input
            v-model="formData.paramSchemaJson"
            type="textarea"
            :rows="8"
            placeholder='请定义脚本所需参数的数据结构，例如：
[
  {"prop": "appId", "label": "应用 ID", "type": "input", "required": true},
  {"prop": "secret", "label": "密钥", "type": "password", "required": true}
]'
          />
          <div style="margin-top: 8px; color: #909399; font-size: 12px;">
            💡 提示：该结构将在『接口编排』页面自动渲染为表单
          </div>
        </el-form-item>

        <!-- 区块 4: 脚本编辑器 -->
        <el-divider content-position="left">脚本编辑器</el-divider>

        <el-form-item label="脚本正文" prop="scriptContent">
          <el-input
            v-model="formData.scriptContent"
            type="textarea"
            :rows="15"
            placeholder="// 可用内置变量：
//   data: 报文 Map 对象 (可直接读写)
//   params: Schema 对应的动态参数 Map
//   log: 日志工具

// 示例代码：
log.info('开始执行策略：' + params.appId)
data.signature = md5(params.secret + data.body)"
          />
          <div style="margin-top: 8px; color: #909399; font-size: 12px;">
            💡 提示：使用 Groovy 语法编写业务逻辑
          </div>
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">
            保存并发布
          </el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Search,
  Refresh,
  Plus,
  Setting
} from '@element-plus/icons-vue'
import axios from 'axios'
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

// 搜索表单
const searchForm = reactive({
  strategyCode: '',
  strategyName: '',
  strategyType: ''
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
  projectCode: '',
  strategyCode: '',
  strategyName: '',
  strategyType: 'PRE',
  scriptLanguage: 'GROOVY',
  paramSchemaJson: '',
  scriptContent: '',
  description: '',
  status: 1
})

// 表单验证规则
const formRules = reactive({
  strategyCode: [
    { required: true, message: '请输入策略 CODE', trigger: 'blur' }
  ],
  strategyName: [
    { required: true, message: '请输入策略名称', trigger: 'blur' }
  ],
  strategyType: [
    { required: true, message: '请选择策略类型', trigger: 'change' }
  ],
  paramSchemaJson: [
    { 
      required: false,
      message: '请输入有效的 JSON 格式',
      validator: (rule, value, callback) => {
        try {
          if (value && value.trim()) {
            JSON.parse(value)
          }
          callback()
        } catch (e) {
          callback(new Error('请输入有效的 JSON 格式'))
        }
      },
      trigger: 'blur'
    }
  ],
  scriptContent: [
    { required: true, message: '请输入脚本内容', trigger: 'blur' }
  ]
})

// 计算对话框标题
const dialogTitle = computed(() => (isEdit.value ? '编辑策略' : '新增策略'))

// 获取项目编码（从 localStorage）
const getProjectCode = () => {
  const savedProject = localStorage.getItem('currentProject')
  if (savedProject) {
    try {
      const project = JSON.parse(savedProject)
      return project.code || 'DEFAULT_PROJECT'
    } catch (e) {
      console.error('解析项目编码失败:', e)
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
    
    if (searchForm.strategyCode) params.strategyCode = searchForm.strategyCode
    if (searchForm.strategyName) params.strategyName = searchForm.strategyName
    if (searchForm.strategyType) params.strategyType = searchForm.strategyType
    
    console.log('请求参数:', params)
    
    const response = await axios.get('/api/strategy-template/list', { params })
    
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
  searchForm.strategyCode = ''
  searchForm.strategyName = ''
  searchForm.strategyType = ''
  pagination.currentPage = 1
  loadData()
}

// 新增
const handleAdd = () => {
  isEdit.value = false
  Object.assign(formData, {
    id: null,
    projectCode: getProjectCode(),
    strategyCode: '',
    strategyName: '',
    strategyType: 'PRE',
    scriptLanguage: 'GROOVY',
    paramSchemaJson: '',
    scriptContent: '',
    description: '',
    status: 1
  })
  dialogVisible.value = true
}

// 编辑
const handleEdit = async (row) => {
  isEdit.value = true
  
  // 先查询详情
  try {
    const response = await axios.get(`/api/strategy-template/${row.id}`)
    if (response.data.code === 200) {
      const detail = response.data.data
      Object.assign(formData, {
        id: detail.id,
        projectCode: detail.projectCode,
        strategyCode: detail.strategyCode,
        strategyName: detail.strategyName,
        strategyType: detail.strategyType,
        scriptLanguage: detail.scriptLanguage || 'GROOVY',
        paramSchemaJson: detail.paramSchemaJson || '',
        scriptContent: detail.scriptContent || '',
        description: detail.description || '',
        status: detail.status !== undefined ? detail.status : 1
      })
      dialogVisible.value = true
    } else {
      ElMessage.error('获取详情失败')
    }
  } catch (error) {
    console.error('获取详情失败:', error)
    ElMessage.error('获取详情失败')
  }
}

// 删除
const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定要删除策略 "${row.strategyName}" 吗？`,
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      const response = await axios.delete(`/api/strategy-template/${row.id}`)
      if (response.data.code === 200) {
        ElMessage.success('删除成功')
        loadData()
      } else {
        ElMessage.error(response.data.message || '删除失败')
      }
    } catch (error) {
      console.error('删除失败:', error)
      ElMessage.error('删除失败')
    }
  }).catch(() => {
    ElMessage.info('已取消删除')
  })
}

// 提交表单
const handleSubmit = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitting.value = true
      
      try {
        // 确保项目编码存在
        formData.projectCode = getProjectCode()
        
        // 调试：打印提交的数据
        console.log('提交的表单数据:', JSON.parse(JSON.stringify(formData)))
        
        // 调用后端 API
        const response = await axios.post('/api/strategy-template/save', formData)
        
        if (response.data.code === 200) {
          ElMessage.success(isEdit.value ? '更新成功' : '新增成功')
          dialogVisible.value = false
          loadData()
        } else {
          ElMessage.error(response.data.message || '操作失败')
        }
      } catch (error) {
        console.error('保存失败:', error)
        const errorMsg = error.response?.data?.message || error.message || '保存失败，请稍后重试'
        ElMessage.error(errorMsg)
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
  pagination.currentPage = 1
  loadData()
}

const handleCurrentChange = (page) => {
  pagination.currentPage = page
  loadData()
}

// 项目切换处理 (由 SystemHeader 组件触发)
const handleProjectChange = (projectCode) => {
  console.log('切换到项目:', projectCode)
}

// 初始化
onMounted(() => {
  loadData()
})
</script>

<style scoped>
.strategy-engine-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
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

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

/* 深选择器用于覆盖 Element Plus 默认样式 */
:deep(.el-drawer__body) {
  overflow-y: auto;
  padding: 20px;
}

:deep(.el-radio-group) {
  display: flex;
}

:deep(.el-radio-button) {
  flex: 1;
}

/* 表单区块间距优化 */
:deep(.el-divider--horizontal) {
  margin: 20px 0 15px 0;
}

:deep(.el-form-item__label) {
  font-weight: 500;
}

/* 提示信息样式 */
.hint-text {
  margin-top: 8px;
  color: #909399;
  font-size: 12px;
  line-height: 1.5;
}
</style>
