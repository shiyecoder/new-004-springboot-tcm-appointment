<template>
  <div class="login-page">
    <section class="login-art">
      <div class="bg" />
      <div class="rings" />
      <div class="en">QIHUANG TANG · THERAPY CLINIC</div>
      <h1>岐黄堂理疗馆</h1>
      <p>预约排班、疗程核销、营收统计，一套系统把推拿针灸的每一次服务记录清楚。</p>
      <div class="verse">经脉者，所以能决死生，处百病，调虚实，不可不通。</div>
      <div class="med">系统支持 顾客 / 技师 / 前台 / 馆长 四类角色</div>
      <div class="seal">岐黄<br />堂记</div>
    </section>

    <section class="login-form-wrap">
      <div class="login-box">
        <h2>账号登录</h2>
        <div class="tip">请使用馆内分配的账号登录；忘记密码请联系前台重置</div>

        <el-form :model="form" @submit.prevent="onSubmit">
          <div class="fg">
            <label>账号</label>
            <el-input v-model="form.username" size="large" placeholder="请输入账号" autocomplete="username" />
          </div>
          <div class="fg">
            <label>密码</label>
            <el-input v-model="form.password" type="password" size="large" show-password
                      placeholder="请输入密码" autocomplete="current-password" @keyup.enter="onSubmit" />
          </div>
          <el-button type="primary" size="large" class="submit" :loading="loading" @click="onSubmit">
            登 录
          </el-button>
        </el-form>

        <div class="roles">
          <span v-for="r in demos" :key="r.username" :class="{ on: form.username === r.username }"
                @click="fill(r)">{{ r.label }}</span>
        </div>
        <div class="copy">演示账号 admin / admin123　·　© 2026 岐黄堂理疗馆</div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login } from '../store/user'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const form = reactive({ username: 'admin', password: 'admin123' })

const demos = [
  { label: '馆长', username: 'admin' },
  { label: '前台', username: 'qiantai01' },
  { label: '技师', username: 'chenmb' },
  { label: '顾客', username: 'xuyunshu' }
]

function fill(r) {
  form.username = r.username
  form.password = 'admin123'
}

async function onSubmit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  loading.value = true
  try {
    const data = await login({ ...form })
    ElMessage.success(`欢迎回来，${data.userInfo.realName || data.userInfo.username}`)
    // 顾客进门户；技师看板无权限，直接落到服务记录
    const role = data.userInfo.roleCode
    const target = role === 'customer' ? '/portal/home' : (role === 'therapist' ? '/records' : '/dashboard')
    router.replace(route.query.redirect || target)
  } catch (e) {
    // 错误提示由请求拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page { min-height: 100vh; display: grid; grid-template-columns: 1.08fr .92fr; background: var(--paper); }
.login-art {
  position: relative; overflow: hidden; color: #eef6f2; padding: 54px 56px;
  display: flex; flex-direction: column;
  background: linear-gradient(150deg, #12382f 0%, #1a5346 52%, #21614f 100%);
}
/* 主题背景图：馆内实景叠加绿色蒙版，保证文字可读 */
.bg {
  position: absolute; inset: 0;
  background: url('../assets/login-bg.jpg') center/cover no-repeat;
  opacity: .28; mix-blend-mode: luminosity;
}
.rings {
  position: absolute; right: -70px; top: 40px; width: 300px; height: 300px;
  border-radius: 50%; border: 1px solid rgba(255, 255, 255, .12);
}
.rings::before, .rings::after {
  content: ""; position: absolute; border-radius: 50%; border: 1px solid rgba(255, 255, 255, .1);
}
.rings::before { inset: 42px; }
.rings::after { inset: 92px; }
.login-art h1 { font-family: var(--serif); font-size: 34px; letter-spacing: 3px; margin: 26px 0 0; position: relative; }
.login-art .en { font-size: 11px; letter-spacing: 4px; color: #8fb3a8; position: relative; }
.login-art p { font-size: 13.5px; color: #c3d9d0; max-width: 400px; margin: 14px 0 0; position: relative; }
.login-art .verse {
  margin-top: 26px; font-family: var(--serif); font-size: 15px; color: #d9e7e1;
  line-height: 2; max-width: 380px; position: relative;
}
.login-art .med { margin-top: auto; font-size: 12px; color: #a9c6bc; position: relative; }
.seal {
  position: absolute; right: 54px; bottom: 54px; width: 82px; height: 82px;
  border: 3px solid rgba(201, 162, 39, .55); border-radius: 8px;
  display: grid; place-items: center; font-family: var(--serif);
  font-size: 13px; line-height: 1.25; color: rgba(201, 162, 39, .85);
  letter-spacing: 2px; transform: rotate(-6deg);
}
.login-form-wrap { display: grid; place-items: center; padding: 40px; }
.login-box { width: 100%; max-width: 356px; }
.login-box h2 { font-family: var(--serif); font-size: 24px; margin: 0 0 4px; }
.login-box .tip { font-size: 12.5px; color: var(--ink-2); margin-bottom: 26px; }
.login-box .fg { margin-bottom: 15px; }
.login-box .fg label { display: block; font-size: 12.5px; color: var(--ink-2); margin-bottom: 6px; }
.login-box :deep(.el-input__wrapper) { height: 42px; border-radius: 9px; }
.login-box .submit { width: 100%; height: 44px; font-size: 14px; margin-top: 6px; letter-spacing: 4px; }
.login-box .roles { display: flex; gap: 6px; margin-top: 18px; }
.login-box .roles span {
  flex: 1; text-align: center; font-size: 11.5px; padding: 5px 0; border-radius: 6px;
  background: #f1ecdf; color: var(--ink-2); cursor: pointer; border: 1px solid transparent;
}
.login-box .roles span.on { background: var(--green-100); color: var(--green-800); border-color: #bcd8cd; }
.login-box .copy { margin-top: 26px; font-size: 11.5px; color: var(--ink-3); text-align: center; }
</style>
