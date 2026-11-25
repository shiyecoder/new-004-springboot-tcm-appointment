<template>
  <div class="admin">
    <aside class="side">
      <div class="brand">
        <h1>岐黄堂 · 理疗馆</h1>
        <small>THERAPY &amp; COURSE</small>
      </div>
      <div class="nav">
        <template v-for="m in menus" :key="m.id">
          <div v-if="!m.path" class="group">{{ m.name }}</div>
          <router-link v-else :to="m.path" :class="{ on: isActive(m.path) }">
            <el-icon :size="14"><component :is="iconOf(m.icon)" /></el-icon>
            <span>{{ m.name }}</span>
          </router-link>
          <template v-if="m.children && m.children.length">
            <template v-for="c in m.children" :key="c.id">
              <router-link v-if="!c.path" :to="m.path || '/'" class="sub-hidden" style="display:none" />
              <router-link v-else :to="c.path" :class="{ on: isActive(c.path) }">
                <el-icon :size="14"><component :is="iconOf(c.icon)" /></el-icon>
                <span>{{ c.name }}</span>
              </router-link>
            </template>
          </template>
        </template>
      </div>
      <div class="foot">v1.0 · 毕设演示环境</div>
    </aside>

    <div class="main">
      <header class="top">
        <div class="crumb">岐黄堂 / <b>{{ currentTitle }}</b></div>
        <div class="spacer" />
        <span class="pill">{{ roleLabel }}</span>
        <el-dropdown @command="onCommand">
          <div class="who">
            <img class="avatar" :src="avatar" alt="头像" />
            <span>{{ state.user?.realName || state.user?.username }}</span>
            <el-icon><ArrowDown /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人中心</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </header>
      <div class="content">
        <router-view />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getMenus } from '../api'
import { useUser, logout, ROLE_LABEL } from '../store/user'

const state = useUser()
const route = useRoute()
const router = useRouter()
const menus = ref([])

const roleLabel = computed(() => ROLE_LABEL[state.user?.roleCode] || '')
const currentTitle = computed(() => route.meta.title || '工作台')
const avatar = computed(() => state.user?.avatar || '/uploads/seed/avatar/01.jpg')

// 图标名 → Element Plus 图标（与 design/icons.svg 一一对应）
const ICONS = {
  dashboard: 'Odometer', item: 'Files', therapist: 'User', calendar: 'Calendar',
  appointment: 'Tickets', scan: 'FullScreen', card: 'Postcard', record: 'Document',
  chart: 'TrendCharts', notice: 'Bell', user: 'UserFilled', role: 'Avatar',
  menu: 'Menu', log: 'Clock'
}

function iconOf(name) {
  return ICONS[name] || 'Menu'
}

function isActive(path) {
  return route.path === path || route.path.startsWith(path + '/')
}

async function loadMenus() {
  try {
    const res = await getMenus()
    menus.value = res.data || []
  } catch (e) {
    // 菜单接口失败不阻塞页面，退化为空侧栏
    menus.value = []
  }
}

async function onCommand(cmd) {
  if (cmd === 'profile') {
    router.push('/profile')
  } else if (cmd === 'logout') {
    await logout()
    ElMessage.success('已退出登录')
    router.replace('/login')
  }
}

onMounted(loadMenus)
</script>

<style scoped>
.admin { display: flex; min-height: 100vh; }
.side {
  width: 218px; flex: 0 0 218px;
  background: linear-gradient(180deg, var(--green-900) 0%, #0f332b 100%);
  color: #d9e7e1; padding: 18px 0 24px;
  display: flex; flex-direction: column;
}
.brand { padding: 0 20px 18px; border-bottom: 1px solid rgba(255, 255, 255, .1); }
.brand h1 { font-family: var(--serif); font-size: 17px; color: #fff; letter-spacing: 1px; margin: 0; font-weight: 600; }
.brand small { font-size: 11px; color: #8fb3a8; letter-spacing: 2px; }
.nav { padding: 12px 10px; flex: 1; overflow-y: auto; }
.nav .group { font-size: 11px; color: #6f958a; padding: 12px 10px 6px; letter-spacing: 1px; }
.nav a {
  display: flex; align-items: center; gap: 9px;
  padding: 9px 12px; border-radius: 8px; font-size: 13.5px;
  color: #cfe0da; margin-bottom: 2px;
}
.nav a:hover { background: rgba(255, 255, 255, .07); color: #fff; }
.nav a.on { background: var(--green-700); color: #fff; box-shadow: inset 3px 0 0 var(--gold-500); }
.side .foot { padding: 10px 20px 0; font-size: 11px; color: #5f857a; }

.main { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.top {
  height: 58px; background: var(--paper-2); border-bottom: 1px solid var(--line);
  display: flex; align-items: center; padding: 0 24px; gap: 14px;
}
.top .crumb { font-size: 13px; color: var(--ink-2); }
.top .crumb b { color: var(--ink); font-weight: 600; }
.top .spacer { flex: 1; }
.top .who { display: flex; align-items: center; gap: 8px; font-size: 13px; cursor: pointer; }
.avatar { width: 30px; height: 30px; border-radius: 50%; object-fit: cover; background: var(--green-100); }
.pill {
  font-size: 11.5px; padding: 2px 9px; border-radius: 20px;
  background: var(--gold-100); color: var(--gold-600); border: 1px solid #eddfae;
}
.content { padding: 22px 24px 32px; flex: 1; }
</style>
