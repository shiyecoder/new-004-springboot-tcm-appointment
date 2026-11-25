import { createRouter, createWebHistory } from 'vue-router'
import { useUser } from '../store/user'

const routes = [
  { path: '/', redirect: '/dashboard' },
  { path: '/login', name: 'login', component: () => import('../views/Login.vue'), meta: { public: true } },

  {
    path: '/',
    component: () => import('../layout/AdminLayout.vue'),
    children: [
      { path: 'dashboard', name: 'dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '经营看板' } },
      { path: 'items', name: 'items', component: () => import('../views/Items.vue'), meta: { title: '理疗项目' } },
      { path: 'therapists', name: 'therapists', component: () => import('../views/Therapists.vue'), meta: { title: '技师档案' } },
      { path: 'schedules', name: 'schedules', component: () => import('../views/Schedules.vue'), meta: { title: '排班维护' } },
      { path: 'appointments', name: 'appointments', component: () => import('../views/Appointments.vue'), meta: { title: '预约管理' } },
      { path: 'checkin', name: 'checkin', component: () => import('../views/Checkin.vue'), meta: { title: '到店核销' } },
      { path: 'cards', name: 'cards', component: () => import('../views/Cards.vue'), meta: { title: '疗程卡' } },
      { path: 'records', name: 'records', component: () => import('../views/Records.vue'), meta: { title: '服务记录' } },
      { path: 'stats', name: 'stats', component: () => import('../views/Stats.vue'), meta: { title: '统计报表' } },
      { path: 'notices', name: 'notices', component: () => import('../views/Notices.vue'), meta: { title: '公告管理' } },
      { path: 'profile', name: 'profile', component: () => import('../views/Profile.vue'), meta: { title: '个人中心' } },
      { path: 'sys/users', name: 'sysUsers', component: () => import('../views/system/SysUsers.vue'), meta: { title: '用户管理' } },
      { path: 'sys/roles', name: 'sysRoles', component: () => import('../views/system/SysRoles.vue'), meta: { title: '角色权限' } },
      { path: 'sys/menus', name: 'sysMenus', component: () => import('../views/system/SysMenus.vue'), meta: { title: '菜单管理' } },
      { path: 'logs', name: 'logs', component: () => import('../views/Logs.vue'), meta: { title: '操作日志' } }
    ]
  },

  {
    path: '/portal',
    component: () => import('../layout/PortalLayout.vue'),
    children: [
      { path: '', redirect: '/portal/home' },
      { path: 'home', name: 'portalHome', component: () => import('../views/portal/Home.vue'), meta: { title: '理疗项目' } },
      { path: 'book', name: 'portalBook', component: () => import('../views/portal/Book.vue'), meta: { title: '在线预约' } },
      { path: 'orders', name: 'portalOrders', component: () => import('../views/portal/MyAppointments.vue'), meta: { title: '我的预约' } },
      { path: 'cards', name: 'portalCards', component: () => import('../views/portal/MyCards.vue'), meta: { title: '我的疗程卡' } },
      { path: 'records', name: 'portalRecords', component: () => import('../views/portal/MyRecords.vue'), meta: { title: '服务记录' } },
      { path: 'profile', name: 'portalProfile', component: () => import('../views/Profile.vue'), meta: { title: '个人中心' } }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const state = useUser()
  if (to.meta.public) {
    return next()
  }
  if (!state.token) {
    return next({ path: '/login', query: { redirect: to.fullPath } })
  }
  const role = state.user?.roleCode
  // 顾客只能走门户，员工只能走后台，避免越权看到不该看的页面
  if (role === 'customer' && !to.path.startsWith('/portal')) {
    return next('/portal/home')
  }
  if (role && role !== 'customer' && to.path.startsWith('/portal')) {
    return next('/dashboard')
  }
  // 技师没有经营看板权限，直接落到本人服务记录，避免 403
  if (role === 'therapist' && to.path === '/dashboard') {
    return next('/records')
  }
  next()
})

export default router
