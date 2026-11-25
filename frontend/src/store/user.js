import { reactive } from 'vue'
import { getProfile, login as apiLogin, logout as apiLogout } from '../api'

/**
 * 登录态：token 存 localStorage，用户资料放 reactive 供布局与个人中心共享。
 * 不引 pinia，项目状态量小，reactive 单例足够。
 */
const state = reactive({
  token: localStorage.getItem('tcm_token') || '',
  user: JSON.parse(localStorage.getItem('tcm_user') || 'null'),
  permissions: JSON.parse(localStorage.getItem('tcm_perms') || '[]'),
  menus: []
})

export function useUser() {
  return state
}

export async function login(form) {
  const res = await apiLogin(form)
  const data = res.data
  state.token = data.token
  state.user = data.userInfo
  state.permissions = data.permissions || []
  localStorage.setItem('tcm_token', data.token)
  localStorage.setItem('tcm_user', JSON.stringify(data.userInfo))
  localStorage.setItem('tcm_perms', JSON.stringify(state.permissions))
  return data
}

export async function refreshProfile() {
  const res = await getProfile()
  state.user = res.data
  state.permissions = res.data.permissions || []
  localStorage.setItem('tcm_user', JSON.stringify(res.data))
  localStorage.setItem('tcm_perms', JSON.stringify(state.permissions))
  return res.data
}

export async function logout() {
  try {
    await apiLogout()
  } catch (e) {
    // 令牌可能已过期，忽略退出接口失败
  }
  state.token = ''
  state.user = null
  state.permissions = []
  state.menus = []
  localStorage.removeItem('tcm_token')
  localStorage.removeItem('tcm_user')
  localStorage.removeItem('tcm_perms')
}

/** 角色判断：顾客走门户，其余走后台 */
export function isCustomer() {
  return state.user && state.user.roleCode === 'customer'
}

export function hasPerm(code) {
  if (!state.user) return false
  if (state.user.roleCode === 'manager') return true
  return state.permissions.includes(code)
}

/** 全系统统一的时间格式化入口（页面不各自实现） */
export const ROLE_LABEL = {
  manager: '馆长',
  reception: '前台',
  therapist: '技师',
  customer: '顾客'
}
