import axios from 'axios'
import { getToken } from '@/utils/auth'
import { ElMessage } from 'element-plus'

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 15000
})

// 请求拦截器：附带 token
service.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token) {
      config.headers['Authorization'] = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截器：统一处理错误
service.interceptors.response.use(
  (response) => {
    const res = response.data
    // 按后端约定调整：此处假设后端返回 { code, message, data }
    if (res.code !== undefined && res.code !== 0 && res.code !== 200) {
      if (!response.config.silent) ElMessage.error(res.message || '请求失败')
      if (res.code === 401) {
        handleUnauthorized(response.config)
      }
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    if(['post','put','patch','delete'].includes(response.config.method?.toLowerCase()) && !response.config.url?.startsWith('/auth') && !/\/(quote|options|preview)$/.test(response.config.url||'')) window.dispatchEvent(new Event('crm:business-changed'))
    return res
  },
  (error) => {
    if (error.response?.status === 401) {
      handleUnauthorized(error.config)
      if (['/auth/login'].includes(error.config?.url)) {
        ElMessage.error(error.response.data?.message || '账号或密码错误')
      }
    } else {
      if (!error.config?.silent) ElMessage.error(error.response?.data?.message || '网络异常，请稍后重试')
    }
    return Promise.reject(error)
  }
)

function handleUnauthorized(config) {
  if (config?.skipAuthRedirect) return
  if (['/auth/login'].includes(config?.url)) return
  const token = getToken()
  if (!token) return
  const requestToken = config?.headers?.Authorization
  if (requestToken && requestToken !== `Bearer ${token}`) return
  ElMessage.error('登录已过期，请重新登录')
  localStorage.removeItem('crm_token')
  localStorage.removeItem('crm_user')
  window.dispatchEvent(new Event('crm:unauthorized'))
}

export default service
