<template>
  <div class="portal">
    <header class="pnav">
      <div class="logo">岐黄<em>堂</em></div>
      <nav>
        <router-link to="/portal/home" :class="{ on: route.path === '/portal/home' }">理疗项目</router-link>
        <router-link to="/portal/book" :class="{ on: route.path === '/portal/book' }">在线预约</router-link>
        <router-link to="/portal/orders" :class="{ on: route.path === '/portal/orders' }">我的预约</router-link>
        <router-link to="/portal/cards" :class="{ on: route.path === '/portal/cards' }">我的疗程卡</router-link>
        <router-link to="/portal/records" :class="{ on: route.path === '/portal/records' }">服务记录</router-link>
      </nav>
      <div class="spacer" />
      <el-dropdown @command="onCommand">
        <div class="who">
          <span class="muted">{{ state.user?.realName || state.user?.username }}</span>
          <img class="avatar" :src="avatar" alt="头像" />
        </div>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="profile">个人中心</el-dropdown-item>
            <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </header>
    <div class="portal-body">
      <router-view />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUser, logout } from '../store/user'

const state = useUser()
const route = useRoute()
const router = useRouter()
const avatar = computed(() => state.user?.avatar || '/uploads/seed/customer/01.jpg')

async function onCommand(cmd) {
  if (cmd === 'profile') {
    router.push('/portal/profile')
  } else if (cmd === 'logout') {
    await logout()
    ElMessage.success('已退出登录')
    router.replace('/login')
  }
}
</script>

<style scoped>
.portal { min-height: 100vh; background: var(--paper); }
.pnav {
  height: 64px; background: rgba(255, 253, 247, .96); border-bottom: 1px solid var(--line);
  display: flex; align-items: center; padding: 0 40px; gap: 26px;
  position: sticky; top: 0; z-index: 20; backdrop-filter: blur(6px);
}
.pnav .logo { font-family: var(--serif); font-size: 18px; color: var(--green-800); letter-spacing: 2px; }
.pnav .logo em { font-style: normal; color: var(--gold-600); }
.pnav nav { display: flex; gap: 22px; font-size: 13.5px; color: var(--ink-2); }
.pnav nav a { padding-bottom: 4px; border-bottom: 2px solid transparent; }
.pnav nav a.on { color: var(--green-700); font-weight: 600; border-bottom-color: var(--green-700); }
.pnav .spacer { flex: 1; }
.who { display: flex; align-items: center; gap: 10px; cursor: pointer; }
.avatar { width: 32px; height: 32px; border-radius: 50%; object-fit: cover; }
</style>
