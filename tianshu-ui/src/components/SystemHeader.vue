<template>
  <el-header class="system-header">
    <div class="header-left">
      <div class="logo-container">
        <div class="logo-icon">天</div>
        <span class="logo-text">天枢 · TianShu</span>
      </div>
    </div>
    <div class="header-right">
      <!-- 项目选择器 -->
      <el-dropdown @command="handleProjectCommand" trigger="click">
        <span class="project-selector">
          <el-icon><folder /></el-icon>
          当前项目：{{ currentProjectName }}
          <el-icon><arrow-down /></el-icon>
        </span>
        <template #dropdown>
          <el-dropdown-menu class="project-menu">
            <el-dropdown-item
              v-for="project in projectList"
              :key="project.projectCode"
              :command="project.projectCode"
              :disabled="project.projectCode === currentProjectCode"
            >
              <el-icon v-if="project.projectCode === currentProjectCode" style="color: #67C23A; margin-right: 8px;">
                <check />
              </el-icon>
              <el-icon v-else style="margin-right: 8px; visibility: hidden;">
                <check />
              </el-icon>
              {{ project.projectName }}
            </el-dropdown-item>
            <el-divider style="margin: 4px 0;" />
            <el-dropdown-item command="add-project" divided>
              <el-icon><plus /></el-icon>
              新增项目
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
      
      <el-divider direction="vertical" />
      
      <!-- 用户信息 -->
      <div class="user-info">
        <el-avatar :size="32" src="https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png" />
        <span>tianshu</span>
        <el-button link type="danger" style="margin-left: 10px; color: white;" @click="handleLogout">退出登录</el-button>
      </div>
    </div>
  </el-header>
  
  <!-- 新增项目对话框 -->
  <el-dialog
    v-model="addDialogVisible"
    title="新增项目"
    width="600px"
    :close-on-click-modal="false"
    @closed="resetAddForm"
  >
    <el-form
      ref="addFormRef"
      :model="addForm"
      :rules="addFormRules"
      label-width="100px"
    >
      <el-form-item label="项目编码" prop="projectCode">
        <el-input
          v-model="addForm.projectCode"
          placeholder="请输入项目编码（如：PROJECT_ECOMMERCE）"
        />
        <div class="form-tip">项目编码全局唯一，建议使用大写字母、数字和下划线</div>
      </el-form-item>
      
      <el-form-item label="项目名称" prop="projectName">
        <el-input
          v-model="addForm.projectName"
          placeholder="请输入项目名称"
        />
      </el-form-item>
      
      <el-form-item label="项目描述" prop="description">
        <el-input
          v-model="addForm.description"
          type="textarea"
          :rows="4"
          placeholder="请输入项目描述（可选）"
        />
      </el-form-item>
    </el-form>
    
    <template #footer>
      <el-button @click="addDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleAddSubmit" :loading="addSubmitting">
        确定
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Folder, ArrowDown, Check, Plus } from '@element-plus/icons-vue'
import request from '@/utils/request'

const router = useRouter()

// 项目列表
const projectList = ref([])

// 当前项目 Code（隐藏组件，用于存储）
const currentProjectCode = ref('')

// 当前项目名称（显示用）
const currentProjectName = ref('加载中...')

// 新增对话框相关
const addDialogVisible = ref(false)
const addFormRef = ref(null)
const addSubmitting = ref(false)
const addForm = ref({
  projectCode: '',
  projectName: '',
  description: ''
})

// 表单验证规则
const addFormRules = {
  projectCode: [
    { required: true, message: '请输入项目编码', trigger: 'blur' },
    { pattern: /^[A-Z][A-Z0-9_]*$/, message: '项目编码需以大写字母开头，只能包含大写字母、数字和下划线', trigger: 'blur' }
  ],
  projectName: [
    { required: true, message: '请输入项目名称', trigger: 'blur' },
    { min: 2, max: 50, message: '项目名称长度在 2 到 50 个字符', trigger: 'blur' }
  ]
}

// 加载项目列表
const loadProjects = async () => {
  try {
    projectList.value = await request.get('/project/list')
    
    // 先从 localStorage 恢复用户选择的项目
    const savedProject = localStorage.getItem('currentProject')
    if (savedProject) {
      try {
        const project = JSON.parse(savedProject)
        // 检查保存的项目是否在列表中
        const savedProjectInList = projectList.value.find(p => p.projectCode === project.code)
        if (savedProjectInList) {
          // 使用保存的项目
          currentProjectCode.value = savedProjectInList.projectCode
          currentProjectName.value = savedProjectInList.projectName
        } else if (projectList.value.length > 0) {
          // 保存的项目不在列表中，使用第一个项目
          const firstProject = projectList.value[0]
          currentProjectCode.value = firstProject.projectCode
          currentProjectName.value = firstProject.projectName

          // 更新 localStorage
          localStorage.setItem('currentProject', JSON.stringify({
            code: firstProject.projectCode,
            name: firstProject.projectName
          }))
        }
      } catch (e) {
        console.error('解析保存的项目失败:', e)
        // 解析失败，使用第一个项目
        if (projectList.value.length > 0) {
          const firstProject = projectList.value[0]
          currentProjectCode.value = firstProject.projectCode
          currentProjectName.value = firstProject.projectName

          localStorage.setItem('currentProject', JSON.stringify({
            code: firstProject.projectCode,
            name: firstProject.projectName
          }))
        }
      }
    } else if (projectList.value.length > 0) {
      // 没有保存的项目，使用第一个项目
      const firstProject = projectList.value[0]
      currentProjectCode.value = firstProject.projectCode
      currentProjectName.value = firstProject.projectName
      
      // 保存到 localStorage
      localStorage.setItem('currentProject', JSON.stringify({
        code: firstProject.projectCode,
        name: firstProject.projectName
      }))
    }
  } catch (error) {
    // 错误已被拦截器处理，这里可以简单记录
    console.error('加载项目列表失败:', error)
  }
}

// 处理项目切换
const handleProjectCommand = async (command) => {
  if (command === 'add-project') {
    // 打开新增项目对话框
    addDialogVisible.value = true
  } else {
    // 切换项目
    const selectedProject = projectList.value.find(p => p.projectCode === command)
    if (selectedProject) {
      currentProjectCode.value = selectedProject.projectCode
      currentProjectName.value = selectedProject.projectName
      
      // 保存到 localStorage
      localStorage.setItem('currentProject', JSON.stringify({
        code: selectedProject.projectCode,
        name: selectedProject.projectName
      }))
      
      ElMessage.success(`已切换到项目：${selectedProject.projectName}`)
      
      // 触发项目切换事件（父组件可以监听）
      emit('project-change', selectedProject.projectCode)
    }
  }
}

// 重置新增表单
const resetAddForm = () => {
  addForm.value = {
    projectCode: '',
    projectName: '',
    description: ''
  }
  if (addFormRef.value) {
    addFormRef.value.clearValidate()
  }
}

// 提交新增项目
const handleAddSubmit = async () => {
  if (!addFormRef.value) return
  
  await addFormRef.value.validate(async (valid) => {
    if (!valid) return
    
    addSubmitting.value = true
    try {
      const newProject = await request.post('/project', addForm.value)
      ElMessage.success('新增成功')
      
      addDialogVisible.value = false
      
      // 重新加载项目列表
      await loadProjects()
      
      // 自动切换到新增的项目
      const addedProject = projectList.value.find(p => p.projectCode === addForm.value.projectCode)
      if (addedProject) {
        currentProjectCode.value = addedProject.projectCode
        currentProjectName.value = addedProject.projectName
        
        // 保存到 localStorage
        localStorage.setItem('currentProject', JSON.stringify({
          code: addedProject.projectCode,
          name: addedProject.projectName
        }))
        
        ElMessage.success(`已切换到项目：${addedProject.projectName}`)
        emit('project-change', addedProject.projectCode)
      }
    } catch (error) {
      console.error('新增失败:', error)
      // 错误消息已由拦截器处理
    } finally {
      addSubmitting.value = false
    }
  })
}

// 退出登录
const handleLogout = () => {
  localStorage.removeItem('user')
  localStorage.removeItem('currentProject')
  ElMessage.success('已退出登录')
  window.location.href = '/login'
}

// 定义事件
const emit = defineEmits(['project-change'])

// 初始化
onMounted(() => {
  // 加载项目列表（内部会处理 localStorage 恢复）
  loadProjects()
})

// 暴露方法给父组件
defineExpose({
  getCurrentProjectCode: () => currentProjectCode.value
})
</script>

<style scoped>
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
  user-select: none;
}

.project-selector:hover {
  opacity: 0.9;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
  color: white;
  font-size: 14px;
}

.project-menu {
  min-width: 200px;
}

:deep(.el-dropdown-menu__item) {
  padding: 8px 16px;
}

:deep(.el-dropdown-menu__item.is-disabled) {
  cursor: not-allowed;
  color: #909399;
}

.form-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 5px;
}
</style>
