<template>
  <div>
    <div class="page-head">
      <div>
        <h2>公告管理</h2>
        <p>站内公告与消息模板，可按角色定向推送</p>
      </div>
      <div class="right">
        <el-button type="primary" @click="openCreate">+ 新建公告</el-button>
      </div>
    </div>

    <div class="filter-bar">
      <span class="label">状态</span>
      <el-select v-model="query.status" clearable placeholder="全部状态" class="w220">
        <el-option label="草稿" :value="0" />
        <el-option label="已发布" :value="1" />
        <el-option label="已下线" :value="2" />
      </el-select>
      <span class="label">目标角色</span>
      <el-select v-model="query.targetRole" clearable placeholder="全部角色" class="w220">
        <el-option v-for="(v, k) in ROLE_LABEL" :key="k" :label="v" :value="k" />
      </el-select>
      <el-button type="primary" @click="reload">查询</el-button>
    </div>

    <div class="table-box">
      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
        <el-table-column label="目标角色" min-width="100">
          <template #default="{ row }">{{ row.targetRole ? ROLE_LABEL[row.targetRole] : '全体' }}</template>
        </el-table-column>
        <el-table-column label="状态" min-width="90">
          <template #default="{ row }">
            <span class="tag" :class="statusCls(row.publishStatus)">{{ statusText(row.publishStatus) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" min-width="150">
          <template #default="{ row }">{{ row.publishAt ? fmtMinute(row.publishAt) : '—' }}</template>
        </el-table-column>
        <el-table-column prop="createByName" label="创建人" min-width="90" />
        <el-table-column label="操作" width="190" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.publishStatus !== 1" link type="success" @click="change(row, 1)">发布</el-button>
            <el-button v-else link type="danger" @click="change(row, 2)">下线</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total"
                       v-model:current-page="query.page" v-model:page-size="query.size" @change="load" />
      </div>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑公告' : '新建公告'" width="600px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="标题" required>
          <el-input v-model="form.title" placeholder="例如：国庆假期营业时间调整" />
        </el-form-item>
        <el-form-item label="目标角色">
          <el-select v-model="form.targetRole" clearable placeholder="不选表示全体" style="width: 100%">
            <el-option v-for="(v, k) in ROLE_LABEL" :key="k" :label="v" :value="k" />
          </el-select>
        </el-form-item>
        <el-form-item label="正文" required>
          <el-input v-model="form.content" type="textarea" :rows="5" placeholder="公告正文" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.publishStatus">
            <el-radio :value="0">草稿</el-radio>
            <el-radio :value="1">立即发布</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { noticePage, noticeSave, noticeStatus, noticeUpdate } from '../api'
import { ROLE_LABEL } from '../store/user'
import { fmtMinute } from '../utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const query = reactive({ page: 1, size: 10, status: null, targetRole: '' })
const form = reactive(emptyForm())

function emptyForm() {
  return { id: null, title: '', content: '', targetRole: '', publishStatus: 0 }
}

function statusText(s) {
  return { 0: '草稿', 1: '已发布', 2: '已下线' }[s] || '—'
}

function statusCls(s) {
  return { 0: 'tag-gray', 1: 'tag-green', 2: 'tag-blue' }[s] || 'tag-gray'
}

async function load() {
  loading.value = true
  try {
    const res = await noticePage({ ...query })
    rows.value = res.data.records || []
    total.value = Number(res.data.total || 0)
  } finally {
    loading.value = false
  }
}

function reload() {
  query.page = 1
  load()
}

function openCreate() {
  Object.assign(form, emptyForm())
  dialog.value = true
}

function openEdit(row) {
  Object.assign(form, { ...row })
  dialog.value = true
}

async function save() {
  if (!form.title || !form.content) {
    ElMessage.warning('标题与正文不能为空')
    return
  }
  saving.value = true
  try {
    if (form.id) {
      await noticeUpdate({ ...form })
      if (form.publishStatus === 1) {
        await noticeStatus(form.id, 1)
      }
    } else {
      await noticeSave({ ...form })
    }
    ElMessage.success('已保存')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function change(row, status) {
  const label = status === 1 ? '发布' : '下线'
  await ElMessageBox.confirm(`确认${label}「${row.title}」？`, label, { type: 'warning' })
  await noticeStatus(row.id, status)
  ElMessage.success(`已${label}`)
  load()
}

onMounted(load)
</script>
