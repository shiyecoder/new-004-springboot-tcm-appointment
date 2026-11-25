<template>
  <div>
    <div class="page-head">
      <div>
        <h2>用户管理</h2>
        <p>维护馆长、前台、技师、顾客四类账号，仅馆长可见此页</p>
      </div>
      <div class="right">
        <el-button type="primary" @click="openCreate">+ 新增用户</el-button>
      </div>
    </div>

    <div class="filter-bar">
      <span class="label">角色</span>
      <el-select v-model="query.roleCode" clearable placeholder="全部角色" class="w220">
        <el-option v-for="r in roles" :key="r.code" :label="r.name" :value="r.code" />
      </el-select>
      <span class="label">状态</span>
      <el-select v-model="query.status" clearable placeholder="全部状态" class="w220">
        <el-option label="启用" :value="1" />
        <el-option label="禁用" :value="0" />
      </el-select>
      <el-input v-model="query.keyword" placeholder="账号 / 姓名 / 手机号" class="w220" clearable
                @keyup.enter="reload" />
      <el-button type="primary" @click="reload">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="table-box">
      <el-table :data="rows" v-loading="loading" row-key="id">
        <el-table-column label="头像" width="76">
          <template #default="{ row }">
            <img class="avatar-sm" :src="row.avatar || '/uploads/seed/avatar/01.jpg'" alt="头像" />
          </template>
        </el-table-column>
        <el-table-column prop="username" label="登录账号" min-width="120" />
        <el-table-column prop="realName" label="姓名" min-width="90" />
        <el-table-column prop="phone" label="手机号" min-width="120" />
        <el-table-column label="所属角色" min-width="100">
          <template #default="{ row }">
            <span class="tag" :class="roleCls(row.roleCode)">{{ row.roleName || ROLE_LABEL[row.roleCode] }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="80">
          <template #default="{ row }">
            <span class="tag" :class="row.status === 1 ? 'tag-green' : 'tag-gray'">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="最近登录" min-width="150">
          <template #default="{ row }">{{ fmtTime(row.lastLoginAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="210" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="openReset(row)">重置密码</el-button>
            <el-button link :type="row.status === 1 ? 'danger' : 'success'" @click="toggle(row)">
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                       v-model:current-page="query.page" v-model:page-size="query.size"
                       :page-sizes="[10, 20, 50]" @change="load" />
      </div>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑用户' : '新增用户'" width="540px">
      <el-form :model="form" label-width="86px">
        <el-form-item label="登录账号" required>
          <el-input v-model="form.username" :disabled="!!form.id" placeholder="字母或数字，登录用" />
        </el-form-item>
        <el-form-item label="姓名" required>
          <el-input v-model="form.realName" placeholder="真实姓名" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" maxlength="11" placeholder="11 位手机号" />
        </el-form-item>
        <el-form-item label="所属角色" required>
          <el-select v-model="form.roleCode" placeholder="请选择角色" style="width: 100%">
            <el-option v-for="r in roles" :key="r.code" :label="`${r.name}（${r.code}）`" :value="r.code" />
          </el-select>
        </el-form-item>
        <el-form-item label="初始密码" v-if="!form.id">
          <el-input v-model="form.password" placeholder="留空则默认 123456" />
        </el-form-item>
        <el-form-item label="头像">
          <el-input v-model="form.avatar" placeholder="/uploads/seed/avatar/01.jpg" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="pwdDialog" title="重置密码" width="420px">
      <el-form label-width="86px">
        <el-form-item label="账号">
          <el-input :model-value="pwdRow?.username" disabled />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="newPwd" placeholder="留空重置为 123456" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doReset">确认重置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { roleAll, userPage, userResetPwd, userSave, userStatus, userUpdate } from '../../api'
import { ROLE_LABEL } from '../../store/user'
import { fmtTime } from '../../utils/format'

const roles = ref([])
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const pwdDialog = ref(false)
const pwdRow = ref(null)
const newPwd = ref('')
const query = reactive({ page: 1, size: 10, roleCode: '', status: null, keyword: '' })
const form = reactive(emptyForm())

function emptyForm() {
  return { id: null, username: '', realName: '', phone: '', roleCode: 'reception', password: '', avatar: '/uploads/seed/avatar/01.jpg', status: 1 }
}

function roleCls(code) {
  return { manager: 'tag-gold', reception: 'tag-blue', therapist: 'tag-green', customer: 'tag-gray' }[code] || 'tag-gray'
}

async function load() {
  loading.value = true
  try {
    const res = await userPage(query)
    rows.value = res.data.records || []
    total.value = res.data.total || 0
  } finally {
    loading.value = false
  }
}

function reload() {
  query.page = 1
  load()
}

function reset() {
  query.roleCode = ''
  query.status = null
  query.keyword = ''
  reload()
}

async function loadRoles() {
  const res = await roleAll()
  roles.value = res.data || []
}

function openCreate() {
  Object.assign(form, emptyForm())
  dialog.value = true
}

function openEdit(row) {
  Object.assign(form, { ...emptyForm(), ...row, password: '' })
  dialog.value = true
}

async function save() {
  if (!form.username || !form.realName) {
    ElMessage.warning('账号与姓名必填')
    return
  }
  saving.value = true
  try {
    if (form.id) {
      await userUpdate(form)
      ElMessage.success('已保存')
    } else {
      await userSave(form)
      ElMessage.success('已新增，初始密码 123456')
    }
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

function openReset(row) {
  pwdRow.value = row
  newPwd.value = ''
  pwdDialog.value = true
}

async function doReset() {
  saving.value = true
  try {
    await userResetPwd(pwdRow.value.id, newPwd.value || '123456')
    ElMessage.success('密码已重置')
    pwdDialog.value = false
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  const next = row.status === 1 ? 0 : 1
  await ElMessageBox.confirm(`确认${next === 1 ? '启用' : '禁用'}账号「${row.username}」？`, '提示', { type: 'warning' })
  await userStatus(row.id, next)
  ElMessage.success('已更新')
  load()
}

onMounted(async () => {
  await loadRoles()
  load()
})
</script>
