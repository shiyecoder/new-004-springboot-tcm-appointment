import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

/**
 * 统一请求封装：
 * - 自动带 Bearer token
 * - 401 清理登录态回登录页
 * - 业务错误（4xx）直接弹出后端 message
 */
const request = axios.create({
  baseURL: '/api',
  timeout: 20000
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('tcm_token')
  if (token) {
    config.headers.Authorization = 'Bearer ' + token
  }
  return config
})

request.interceptors.response.use(
  (res) => res.data,
  (err) => {
    const status = err.response ? err.response.status : 0
    const msg = err.response?.data?.message || err.message || '网络异常'
    if (status === 401) {
      localStorage.removeItem('tcm_token')
      localStorage.removeItem('tcm_user')
      if (router.currentRoute.value.path !== '/login') {
        ElMessage.error(msg)
        router.replace('/login')
      }
    } else {
      ElMessage.error(msg)
    }
    return Promise.reject(err)
  }
)

export default request
