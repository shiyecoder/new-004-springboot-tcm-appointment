<template>
  <div>
    <div class="page-head">
      <div>
        <h2>技师档案</h2>
        <p>资质、擅长项目、星级；离职后不可再被预约</p>
      </div>
      <div class="right">
        <el-button type="primary" @click="openCreate">+ 录入技师</el-button>
      </div>
    </div>

    <div class="filter-bar">
      <span class="label">状态</span>
      <el-select v-model="query.status" clearable placeholder="全部" class="w220">
        <el-option label="在职" :value="1" />
        <el-option label="离职" :value="0" />
      </el-select>
      <el-input v-model="query.keyword" placeholder="技师姓名" class="w220" clearable @keyup.enter="reload" />
      <el-button type="primary" @click="reload">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="table-box">
      <el-table :data="rows" v-loading="loading" row-key="id">
        <el-table-column label="头像" width="72">
          <template #default="{ row }">
            <img class="avatar-sm" style="width:38px;height:38px;border-radius:8px"
                 :src="row.avatar || '/uploads/seed/therapist/01.jpg'" alt="头像" />
          </template>
        </el-table-column>
        <el-table-column prop="name" label="姓名" min-width="90" />
        <el-table-column prop="certNo" label="资格证书" min-width="130" />
        <el-table-column prop="skillNames" label="擅长项目" min-width="220" show-overflow-tooltip />
        <el-table-column prop="star" label="星级" min-width="80" align="right">
          <template #default="{ row }"><span class="tag tag-gold">{{ Number(row.star).toFixed(2) }}</span></template>
        </el-table-column>
        <el-table-column prop="intro" label="简介" min-width="200" show-overflow-tooltip />
        <el-table-column label="状态" min-width="80">
          <template #default="{ row }">
            <span class="tag" :class="row.status === 1 ? 'tag-green' : 'tag-gray'">
              {{ row.status === 1 ? '在职' : '离职' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="goSchedule(row)">排班</el-button>
            <el-button v-if="row.status === 1" link type="danger" @click="leave(row)">办理离职</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                       v-model:current-page="query.page" v-model:page-size="query.size"
                       :page-sizes="[10, 20, 50]" @change="load" />
      </div>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑技师' : '录入技师'" width="560px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="姓名" required>
          <el-input v-model="form.name" placeholder="技师姓名" />
        </el-form-item>
        <el-form-item label="关联账号">
          <el-input v-model="form.userId" placeholder="sys_user 中的账号 ID，可留空" />
        </el-form-item>
        <el-form-item label="资格证书">
          <el-input v-model="form.certNo" placeholder="如 ZY-2019-0431" />
        </el-form-item>
        <el-form-item label="擅长项目">
          <el-select v-model="skillIds" multiple placeholder="可多选" style="width: 100%">
            <el-option v-for="i in items" :key="i.id" :label="i.name" :value="String(i.id)" />
          </el-select>
        </el-form-item>
        <el-form-item label="星级">
          <el-input-number v-model="form.star" :min="0" :max="5" :precision="2" :step="0.1" />
        </el-form-item>
        <el-form-item label="头像">
          <el-input v-model="form.avatar" placeholder="/uploads/seed/therapist/01.jpg" />
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="form.intro" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">在职</el-radio>
            <el-radio :value="0">离职</el-radio>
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
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { itemPage, therapistLeave, therapistPage, therapistSave, therapistUpdate } from '../api'

const router = useRouter()
const rows = ref([])
const items = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const skillIds = ref([])
const query = reactive({ page: 1, size: 10, status: null, keyword: '' })
const form = reactive(emptyForm())

function emptyForm() {
  return { id: null, name: '', userId: '', certNo: '', skills: '', star: 5, avatar: '/uploads/seed/therapist/01.jpg', intro: '', status: 1 }
}

async function load() {
  loading.value = true
  try {
    const res = await therapistPage({ ...query })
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

function reset() {
  query.status = null
  query.keyword = ''
  reload()
}

function openCreate() {
  Object.assign(form, emptyForm())
  skillIds.value = []
  dialog.value = true
}

function openEdit(row) {
  Object.assign(form, { ...row, star: Number(row.star) })
  skillIds.value = row.skills ? String(row.skills).split(',') : []
  dialog.value = true
}

async function save() {
  if (!form.name) {
    ElMessage.warning('请填写技师姓名')
    return
  }
  form.skills = skillIds.value.join(',')
  saving.value = true
  try {
    if (form.id) {
      await therapistUpdate({ ...form })
    } else {
      await therapistSave({ ...form })
    }
    ElMessage.success('已保存')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function leave(row) {
  await ElMessageBox.confirm(
    `确认「${row.name}」办理离职？离职后不可再被预约，历史记录保留。`,
    '办理离职', { type: 'warning' }
  )
  await therapistLeave(row.id)
  ElMessage.success('已办理离职')
  load()
}

function goSchedule(row) {
  router.push({ path: '/schedules', query: { therapistId: row.id } })
}

onMounted(async () => {
  await load()
  const res = await itemPage({ page: 1, size: 50 })
  items.value = res.data.records || []
})
</script>
