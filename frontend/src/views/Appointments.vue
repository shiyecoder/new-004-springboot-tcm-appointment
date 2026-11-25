<template>
  <div>
    <div class="page-head">
      <div>
        <h2>预约管理</h2>
        <p>全部预约单；前台可代客预约、改约、取消与爽约标记</p>
      </div>
      <div class="right">
        <el-button type="primary" @click="openCreate">+ 代客预约</el-button>
      </div>
    </div>

    <div class="filter-bar">
      <span class="label">日期</span>
      <el-date-picker v-model="query.date" type="date" value-format="YYYY-MM-DD"
                      placeholder="全部日期" class="w220" clearable style="width: 170px" />
      <span class="label">状态</span>
      <el-select v-model="query.status" clearable placeholder="全部状态" class="w220">
        <el-option v-for="(v, k) in APPOINT_STATUS" :key="k" :label="v.text" :value="Number(k)" />
      </el-select>
      <span class="label">技师</span>
      <el-select v-model="query.therapistId" clearable placeholder="全部技师" class="w220">
        <el-option v-for="t in therapists" :key="t.id" :label="t.name" :value="t.id" />
      </el-select>
      <el-input v-model="query.keyword" placeholder="预约号 / 顾客手机" class="w220" clearable @keyup.enter="reload" />
      <el-button type="primary" @click="reload">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="table-box">
      <el-table :data="rows" v-loading="loading" row-key="id">
        <el-table-column prop="appointNo" label="预约号" min-width="150" />
        <el-table-column label="顾客" min-width="130">
          <template #default="{ row }">
            <div>{{ row.customerName || '—' }}</div>
            <div class="muted">{{ row.customerPhone || '' }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="itemName" label="项目" min-width="130" />
        <el-table-column prop="therapistName" label="技师" min-width="80" />
        <el-table-column label="预约时段" min-width="130">
          <template #default="{ row }">
            <div>{{ fmtDate(row.appointDate) }}</div>
            <div class="muted">{{ row.slotText || '—' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="扣次" min-width="110">
          <template #default="{ row }">
            <span v-if="row.cardNo" class="muted">{{ row.cardNo }}</span>
            <span v-else class="muted">单次支付</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="90">
          <template #default="{ row }">
            <span class="tag" :class="APPOINT_STATUS[row.status]?.cls">
              {{ APPOINT_STATUS[row.status]?.text }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="210" align="right">
          <template #default="{ row }">
            <template v-if="row.status === 0">
              <el-button link type="primary" @click="router.push({ path: '/checkin', query: { no: row.appointNo } })">核销</el-button>
              <el-button link type="primary" @click="openReschedule(row)">改约</el-button>
              <el-button link type="danger" @click="cancel(row)">取消</el-button>
              <el-button link type="warning" @click="absent(row)">爽约</el-button>
            </template>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                       v-model:current-page="query.page" v-model:page-size="query.size"
                       :page-sizes="[10, 20, 50]" @change="load" />
      </div>
    </div>

    <!-- 代客预约 -->
    <el-dialog v-model="createDialog" title="代客预约" width="600px">
      <el-form label-width="88px">
        <el-form-item label="顾客" required>
          <el-select v-model="createForm.customerId" filterable remote :remote-method="searchCustomer"
                     placeholder="输入姓名或手机号搜索" style="width: 100%">
            <el-option v-for="c in customers" :key="c.id" :label="`${c.name} · ${c.phone || ''}`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="项目" required>
          <el-select v-model="createForm.itemId" placeholder="选择项目" style="width: 100%" @change="onItemChange">
            <el-option v-for="i in items" :key="i.id" :label="`${i.name} · ${i.duration} 分钟 · ¥${fmtMoney(i.price)}`" :value="i.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="技师" required>
          <el-select v-model="createForm.therapistId" placeholder="选择技师" style="width: 100%" @change="loadSlots">
            <el-option v-for="t in availableTherapists" :key="t.id" :label="`${t.name}（★${t.star}）`" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期" required>
          <el-date-picker v-model="createForm.date" type="date" value-format="YYYY-MM-DD"
                          :disabled-date="pastDate" placeholder="选择日期" style="width: 100%" @change="loadSlots" />
        </el-form-item>
        <el-form-item label="时段" required>
          <el-select v-model="createForm.scheduleId" placeholder="选择可约时段" style="width: 100%">
            <el-option v-for="s in slots" :key="s.id" :label="`${fmtClock(s.startTime)}-${fmtClock(s.endTime)}`"
                       :value="s.id" :disabled="s.status !== 0" />
          </el-select>
          <span v-if="!slots.length" class="muted" style="margin-left: 8px">该技师当天暂无排班</span>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="createForm.remark" placeholder="如：顾客自述久坐肩颈僵硬" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doCreate">确认预约</el-button>
      </template>
    </el-dialog>

    <!-- 改约 -->
    <el-dialog v-model="rescheduleDialog" title="改约" width="480px">
      <div class="muted" style="margin-bottom: 12px">
        原时段：{{ current.appointDate }} {{ current.slotText }}　·　距开始不足 2 小时请致电前台
      </div>
      <el-form label-width="72px">
        <el-form-item label="新时段">
          <el-select v-model="newScheduleId" placeholder="选择可约时段" style="width: 100%">
            <el-option v-for="s in slots" :key="s.id" :label="`${s.workDate} ${fmtClock(s.startTime)}-${fmtClock(s.endTime)}`"
                       :value="s.id" :disabled="s.status !== 0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rescheduleDialog = false">取消</el-button>
        <el-button type="primary" @click="doReschedule">确认改约</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  appointAbsent, appointCancel, appointCreate, appointPage, appointReschedule,
  itemList, scheduleSlots, therapistAvailable, therapistOptions
} from '../api'
import request from '../api/request'
import { APPOINT_STATUS, fmtClock, fmtDate, fmtMoney } from '../utils/format'

const router = useRouter()
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const therapists = ref([])
const items = ref([])
const slots = ref([])
const customers = ref([])
const availableTherapists = ref([])

const query = reactive({ page: 1, size: 10, date: '', status: null, therapistId: null, keyword: '' })
const createDialog = ref(false)
const rescheduleDialog = ref(false)
const newScheduleId = ref(null)
const current = ref({})
const createForm = reactive(emptyForm())

function emptyForm() {
  return { customerId: null, itemId: null, therapistId: null, date: todayStr(), scheduleId: null, remark: '' }
}

function todayStr() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

function pastDate(d) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return d < today
}

async function load() {
  loading.value = true
  try {
    const res = await appointPage({ ...query })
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
  query.date = ''
  query.status = null
  query.therapistId = null
  query.keyword = ''
  reload()
}

async function openCreate() {
  Object.assign(createForm, emptyForm())
  createDialog.value = true
  if (!items.value.length) {
    const res = await itemList({})
    items.value = res.data || []
  }
  await searchCustomer('')
}

async function searchCustomer(kw) {
  const res = await request.get('/appointment/customer-options', { params: { keyword: kw } })
  customers.value = res.data || []
}

async function onItemChange() {
  createForm.therapistId = null
  createForm.scheduleId = null
  const res = await therapistAvailable(createForm.itemId)
  availableTherapists.value = res.data || []
}

async function loadSlots() {
  createForm.scheduleId = null
  if (!createForm.therapistId || !createForm.date) return
  const res = await scheduleSlots(createForm.therapistId, createForm.date)
  slots.value = res.data || []
}

async function doCreate() {
  if (!createForm.customerId || !createForm.itemId || !createForm.therapistId || !createForm.scheduleId) {
    ElMessage.warning('顾客、项目、技师、时段都要选')
    return
  }
  saving.value = true
  try {
    const res = await appointCreate({ ...createForm })
    ElMessage.success('预约成功：' + res.data.appointNo)
    createDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function cancel(row) {
  const { value } = await ElMessageBox.prompt(
    '开始前 2 小时内取消将按爽约扣 1 次，请填写取消原因',
    '取消预约', { inputPlaceholder: '如：顾客临时有事', confirmButtonText: '确认取消' }
  )
  const res = await appointCancel(row.id, { reason: value })
  ElMessage.success(res.data.message)
  load()
}

async function absent(row) {
  await ElMessageBox.confirm(
    `确认将「${row.appointNo}」标记为爽约？若使用疗程卡将扣 1 次。`, '标记爽约', { type: 'warning' }
  )
  await appointAbsent(row.id)
  ElMessage.success('已标记爽约')
  load()
}

async function openReschedule(row) {
  current.value = row
  newScheduleId.value = null
  const res = await scheduleSlots(row.therapistId, todayStr())
  slots.value = (res.data || []).map((s) => ({ ...s, workDate: todayStr() }))
  const next = new Date()
  next.setDate(next.getDate() + 1)
  const res2 = await scheduleSlots(row.therapistId, `${next.getFullYear()}-${String(next.getMonth() + 1).padStart(2, '0')}-${String(next.getDate()).padStart(2, '0')}`)
  slots.value = slots.value.concat((res2.data || []).map((s) => ({
    ...s, workDate: `${next.getFullYear()}-${String(next.getMonth() + 1).padStart(2, '0')}-${String(next.getDate()).padStart(2, '0')}`
  })))
  rescheduleDialog.value = true
}

async function doReschedule() {
  if (!newScheduleId.value) {
    ElMessage.warning('请选择新时段')
    return
  }
  await appointReschedule(current.value.id, { scheduleId: newScheduleId.value })
  ElMessage.success('已改约')
  rescheduleDialog.value = false
  load()
}

onMounted(async () => {
  await load()
  const res = await therapistOptions()
  therapists.value = res.data || []
})
</script>
