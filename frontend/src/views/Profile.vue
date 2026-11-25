<template>
  <div>
    <div class="page-head">
      <div>
        <h2>个人中心</h2>
        <p>修改资料、修改密码、上传头像（右上角同步显示）</p>
      </div>
    </div>

    <div class="grid g2">
      <div class="card">
        <div class="card-h"><h3>基本资料</h3></div>
        <div class="profile-row">
          <div class="avatar-box">
            <img :src="state.user?.avatar || fallback" alt="头像" class="avatar-lg" />
            <el-upload :show-file-list="false" :http-request="uploadAvatar" accept="image/*">
              <el-button size="small" class="mt8">更换头像</el-button>
            </el-upload>
          </div>
          <div class="flex1">
            <el-form label-width="72px">
              <el-form-item label="账号">
                <el-input :model-value="state.user?.username" disabled />
              </el-form-item>
              <el-form-item label="姓名">
                <el-input v-model="form.realName" />
              </el-form-item>
              <el-form-item label="手机号">
                <el-input v-model="form.phone" />
              </el-form-item>
              <el-form-item label="角色">
                <el-input :model-value="ROLE_LABEL[state.user?.roleCode] || ''" disabled />
              </el-form-item>
            </el-form>
            <el-button type="primary" :loading="saving" @click="saveProfile">保存资料</el-button>
          </div>
        </div>
      </div>

      <div class="card">
        <div class="card-h"><h3>修改密码</h3><span class="sub">至少 6 位</span></div>
        <el-form label-width="88px">
          <el-form-item label="原密码">
            <el-input v-model="pwd.oldPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="新密码">
            <el-input v-model="pwd.newPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="确认新密码">
            <el-input v-model="pwd.confirm" type="password" show-password />
          </el-form-item>
        </el-form>
        <el-button type="primary" @click="savePassword">修改密码</el-button>
        <div class="muted mt14">上次登录：{{ fmtTime(state.user?.lastLoginAt) }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '../api/request'
import { changePassword, updateProfile } from '../api'
import { refreshProfile, ROLE_LABEL, useUser } from '../store/user'
import { fmtTime } from '../utils/format'

const state = useUser()
const saving = ref(false)
const form = reactive({ realName: '', phone: '', avatar: '' })
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const fallback = computed(() => (state.user?.roleCode === 'customer'
  ? '/uploads/seed/customer/01.jpg' : '/uploads/seed/avatar/01.jpg'))

async function saveProfile() {
  saving.value = true
  try {
    await updateProfile({ ...form, avatar: form.avatar || state.user?.avatar })
    await refreshProfile()
    ElMessage.success('资料已更新')
  } finally {
    saving.value = false
  }
}

async function uploadAvatar(opt) {
  const fd = new FormData()
  fd.append('file', opt.file)
  fd.append('bizType', 'avatar')
  const res = await request.post('/file/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
  form.avatar = res.data.url
  await updateProfile({ realName: form.realName, phone: form.phone, avatar: form.avatar })
  await refreshProfile()
  ElMessage.success('头像已更新，右上角已同步')
}

async function savePassword() {
  if (!pwd.oldPassword || !pwd.newPassword) {
    ElMessage.warning('请填写原密码与新密码')
    return
  }
  if (pwd.newPassword !== pwd.confirm) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  await changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
  ElMessage.success('密码已修改，请牢记新密码')
  pwd.oldPassword = ''
  pwd.newPassword = ''
  pwd.confirm = ''
}

onMounted(async () => {
  await refreshProfile()
  form.realName = state.user?.realName || ''
  form.phone = state.user?.phone || ''
  form.avatar = state.user?.avatar || ''
})
</script>

<style scoped>
.profile-row { display: flex; gap: 20px; align-items: flex-start; }
.avatar-box { text-align: center; }
.avatar-lg { width: 84px; height: 84px; border-radius: 14px; object-fit: cover; background: var(--green-100); }
</style>
