<template>
  <div>
    <div class="page-head">
      <div>
        <h2>理疗项目</h2>
        <p>维护可售卖的理疗服务：时长、价格、适用症状</p>
      </div>
      <div class="right">
        <el-button type="primary" @click="openCreate">+ 新增项目</el-button>
      </div>
    </div>

    <div class="filter-bar">
      <span class="label">分类</span>
      <el-select v-model="query.category" clearable placeholder="全部分类" class="w220">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>
      <span class="label">状态</span>
      <el-select v-model="query.status" clearable placeholder="全部状态" class="w220">
        <el-option label="上架" :value="1" />
        <el-option label="下架" :value="0" />
      </el-select>
      <el-input v-model="query.keyword" placeholder="项目名称 / 适用症状" class="w220" clearable
                @keyup.enter="reload" />
      <el-button type="primary" @click="reload">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="table-box">
      <el-table :data="rows" v-loading="loading" row-key="id">
        <el-table-column label="项目图" width="80">
          <template #default="{ row }">
            <img class="thumb" :src="row.cover || '/uploads/seed/item/01.jpg'" alt="项目图" />
          </template>
        </el-table-column>
        <el-table-column prop="name" label="项目名称" min-width="140" />
        <el-table-column prop="category" label="分类" min-width="80">
          <template #default="{ row }">
            <span class="tag" :class="catCls(row.category)">{{ row.category }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="duration" label="单次时长" min-width="90">
          <template #default="{ row }">{{ row.duration }} 分钟</template>
        </el-table-column>
        <el-table-column prop="price" label="单次价格" min-width="100" align="right">
          <template #default="{ row }">¥ {{ fmtMoney(row.price) }}</template>
        </el-table-column>
        <el-table-column prop="indication" label="适用症状" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" min-width="80">
          <template #default="{ row }">
            <span class="tag" :class="row.status === 1 ? 'tag-green' : 'tag-gray'">
              {{ row.status === 1 ? '上架' : '下架' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="router.push('/schedules')">排班</el-button>
            <el-button link :type="row.status === 1 ? 'danger' : 'success'" @click="toggle(row)">
              {{ row.status === 1 ? '下架' : '上架' }}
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

    <el-dialog v-model="dialog" :title="form.id ? '编辑项目' : '新增项目'" width="560px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="项目名称" required>
          <el-input v-model="form.name" placeholder="如：颈肩腰腿推拿" />
        </el-form-item>
        <el-form-item label="分类" required>
          <el-select v-model="form.category" placeholder="请选择" style="width: 100%">
            <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="单次时长" required>
          <el-input-number v-model="form.duration" :min="10" :max="240" :step="5" />
          <span class="muted" style="margin-left: 8px">分钟</span>
        </el-form-item>
        <el-form-item label="单次价格" required>
          <el-input-number v-model="form.price" :min="0" :max="9999" :precision="2" :step="10" />
          <span class="muted" style="margin-left: 8px">元</span>
        </el-form-item>
        <el-form-item label="适用症状">
          <el-input v-model="form.indication" placeholder="如：颈椎病、腰肌劳损" />
        </el-form-item>
        <el-form-item label="项目介绍">
          <el-input v-model="form.intro" type="textarea" :rows="3" placeholder="手法、取穴或注意事项" />
        </el-form-item>
        <el-form-item label="项目配图">
          <el-input v-model="form.cover" placeholder="/uploads/seed/item/01.jpg">
            <template #append>
              <el-upload :show-file-list="false" :http-request="doUpload" accept="image/*">
                <span style="font-size: 12px">上传</span>
              </el-upload>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">上架</el-radio>
            <el-radio :value="0">下架</el-radio>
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
import request from '../api/request'
import { itemPage, itemSave, itemStatus, itemUpdate } from '../api'
import { fmtMoney } from '../utils/format'

const router = useRouter()
const categories = ['推拿', '针灸', '艾灸', '拔罐', '外治']
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const query = reactive({ page: 1, size: 10, category: '', status: null, keyword: '' })
const form = reactive(emptyForm())

function emptyForm() {
  return { id: null, name: '', category: '推拿', duration: 60, price: 198, indication: '', intro: '', cover: '/uploads/seed/item/01.jpg', status: 1 }
}

function catCls(c) {
  return { 推拿: 'tag-green', 针灸: 'tag-blue', 艾灸: 'tag-gold', 拔罐: 'tag-gray', 外治: 'tag-gold' }[c] || 'tag-gray'
}

async function load() {
  loading.value = true
  try {
    const res = await itemPage({ ...query })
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
  query.category = ''
  query.status = null
  query.keyword = ''
  reload()
}

function openCreate() {
  Object.assign(form, emptyForm())
  dialog.value = true
}

function openEdit(row) {
  Object.assign(form, { ...row, price: Number(row.price) })
  dialog.value = true
}

async function save() {
  if (!form.name) {
    ElMessage.warning('请填写项目名称')
    return
  }
  saving.value = true
  try {
    if (form.id) {
      await itemUpdate({ ...form })
    } else {
      await itemSave({ ...form })
    }
    ElMessage.success('已保存')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  const next = row.status === 1 ? 0 : 1
  await ElMessageBox.confirm(
    next === 0 ? `确认下架「${row.name}」？下架后顾客端不再展示。` : `确认上架「${row.name}」？`,
    '操作确认', { type: 'warning' }
  )
  await itemStatus(row.id, next)
  ElMessage.success(next === 1 ? '已上架' : '已下架')
  load()
}

async function doUpload(opt) {
  const fd = new FormData()
  fd.append('file', opt.file)
  fd.append('bizType', 'item')
  const res = await request.post('/file/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
  form.cover = res.data.url
  ElMessage.success('已上传')
}

onMounted(load)
</script>
