<template>
  <el-aside width="220px" class="sidebar">
    <div class="menu-title">功能菜单</div>
    <el-menu
      :default-active="activeMenu"
      background-color="#ffffff"
      text-color="#606266"
      active-text-color="#409EFF"
      style="height: calc(100vh - 60px); overflow-y: auto; border-right: none;"
    >
      <el-menu-item 
        v-for="item in menuItems" 
        :key="item.index"
        :index="item.index"
        @click="handleMenuClick(item.index)"
      >
        <el-icon><component :is="item.icon" /></el-icon>
        <span>{{ item.label }}</span>
      </el-menu-item>
    </el-menu>
  </el-aside>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { 
  Connection, 
  Setting, 
  Menu, 
  Document,
  Monitor,
  DataAnalysis
} from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()

// 定义菜单项
const menuItems = [
  { index: 'dashboard', label: '实时监控大盘', icon: DataAnalysis },
  { index: 'physical-api', label: '物理接口', icon: Connection },
  { index: 'strategy-engine', label: '策略引擎', icon: Setting },
  { index: 'interface-orchestration', label: '接口编排', icon: Menu },
  { index: 'holographic-log', label: '全息日志', icon: Document }
]

// 当前激活的菜单项
const activeMenu = computed(() => {
  // 根据当前路由路径匹配菜单项
  const pathMap = {
    '/dashboard': 'dashboard',
    '/physical-api': 'physical-api',
    '/strategy-engine': 'strategy-engine',
    '/interface-orchestration': 'interface-orchestration',
    '/holographic-log': 'holographic-log'
  }
  return pathMap[route.path] || ''
})

// 菜单点击处理
const handleMenuClick = (index) => {
  const routeMap = {
    'dashboard': '/dashboard',
    'physical-api': '/physical-api',
    'strategy-engine': '/strategy-engine',
    'interface-orchestration': '/interface-orchestration',
    'holographic-log': '/holographic-log'
  }
  
  if (routeMap[index]) {
    router.push(routeMap[index])
  }
}
</script>

<style scoped>
.sidebar {
  background-color: #ffffff;
  border-right: 1px solid #e4e7ed;
  overflow-x: hidden;
  height: calc(100vh - 60px);
  flex-shrink: 0;
}

.menu-title {
  padding: 16px 20px;
  font-size: 14px;
  font-weight: 600;
  color: #909399;
  border-bottom: 1px solid #e4e7ed;
}

.el-menu {
  border-right: none;
}
</style>
