import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

// 创建 axios 实例
const request = axios.create({
  baseURL: '/api', // 基础路径，会自动通过 vite proxy 转发到后端
  timeout: 30000,  // 超时时间 30 秒
})

// 请求拦截器
request.interceptors.request.use(
  config => {
    // 添加 token
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    
    // 添加时间戳防止缓存（可选，仅对 GET 请求）
    if (config.method === 'get') {
      config.params = {
        ...config.params,
        _t: Date.now()
      }
    }
    
    return config
  },
  error => {
    console.error('请求错误:', error)
    return Promise.reject(error)
  }
)

// 响应拦截器
request.interceptors.response.use(
  response => {
    const res = response.data
    
    // 如果返回的状态码不是 200，说明接口有错误
    if (res.code !== 200) {
      ElMessage.error(res.message || '请求失败')
      
      // 401 未授权，跳转登录页
      if (res.code === 401) {
        localStorage.removeItem('user')
        localStorage.removeItem('token')
        router.push('/login')
      }
      
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    
    // 成功则直接返回 data 部分
    return res.data
  },
  error => {
    console.error('响应错误:', error)
    
    // 网络错误处理
    let errorMessage = error.message || '请求失败'
    
    if (error.message.includes('Network Error')) {
      errorMessage = '网络连接失败，请检查后端服务是否启动'
    } else if (error.message.includes('timeout')) {
      errorMessage = '请求超时，请稍后重试'
    } else if (error.response?.status === 404) {
      errorMessage = '请求的资源不存在'
    } else if (error.response?.status === 500) {
      errorMessage = '服务器内部错误'
    } else if (error.response?.status === 401) {
      errorMessage = '未授权，请重新登录'
      localStorage.removeItem('user')
      localStorage.removeItem('token')
      router.push('/login')
    }
    
    ElMessage.error(errorMessage)
    return Promise.reject(error)
  }
)

export default request
