import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import Home from '../views/Home.vue'
import Dashboard from '../views/Dashboard.vue'
import PhysicalApi from '../views/PhysicalApi.vue'
import StrategyEngine from '../views/StrategyEngine.vue'
import HolographicLog from '../views/HolographicLog.vue'
import InterfaceOrchestration from '../views/InterfaceOrchestration.vue'

const routes = [
  {
    path: '/',
    redirect: '/login'
  },
  {
    path: '/login',
    name: 'Login',
    component: Login,
    meta: { title: '登录 - 天枢系统' }
  },
  {
    path: '/home',
    name: 'Home',
    component: Home,
    meta: { title: '首页 - 天枢系统', requiresAuth: true }
  },
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: Dashboard,
    meta: { title: '实时监控大盘 - 天枢系统', requiresAuth: true }
  },
  {
    path: '/physical-api',
    name: 'PhysicalApi',
    component: PhysicalApi,
    meta: { title: '物理接口 - 天枢系统', requiresAuth: true }
  },
  {
    path: '/strategy-engine',
    name: 'StrategyEngine',
    component: StrategyEngine,
    meta: { title: '策略引擎 - 天枢系统', requiresAuth: true }
  },
  {
    path: '/holographic-log',
    name: 'HolographicLog',
    component: HolographicLog,
    meta: { title: '全息日志 - 天枢系统', requiresAuth: true }
  },
  {
    path: '/interface-orchestration',
    name: 'InterfaceOrchestration',
    component: InterfaceOrchestration,
    meta: { title: '接口编排 - 天枢系统', requiresAuth: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫
router.beforeEach((to, from, next) => {
  // 设置页面标题
  document.title = to.meta.title || '天枢系统'
  
  // 检查是否需要登录
  if (to.meta.requiresAuth) {
    const user = localStorage.getItem('user')
    if (!user) {
      next('/login')
      return
    }
  }
  
  // 如果已登录且访问登录页，重定向到首页
  if (to.path === '/login') {
    const user = localStorage.getItem('user')
    if (user) {
      next('/home')
      return
    }
  }
  
  next()
})

export default router
