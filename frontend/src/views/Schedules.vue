<template>
  <div>
    <div class="page-head">
      <div>
        <h2>排班维护</h2>
        <p>按周批量设置可约时段；单元格可临时停用，已约时段不能停用</p>
      </div>
      <div class="right">
        <el-button @click="copyLastWeek">复制上周</el-button>
        <el-button type="primary" @click="dialog = true">批量设时段</el-button>
      </div>
    </div>

    <div class="card">
      <div class="card-h">
        <h3>{{ week.startDate }} — {{ week.endDate }}</h3>
        <span class="sub">{{ week.therapistName }} · 可约 {{ week.bookableCount }} 个 / 已约 {{ week.bookedCount }} 个</span>
        <div class="right">
          <el-select v-model="therapistId" class="w220" placeholder="选择技师" @change="load">
            <el-option v-for="t in therapists" :key="t.id" :label="t.name" :value="t.id" />
          </el-select>
        </div>
      </div>

      <el-table :data="matrix" v-loading="loading" border>
        <el-table-column prop="slot" label="时段" width="120" fixed />
        <el-table-column v-for="d in dateCols" :key="d.date" :label="d.label" min-width="110">
          <template #default="{ row }">
            <div class="cell-slot" :class="statusCls(row.cells[d.date])" @click="toggleCell(row.cells[d.date])">
              {{ statusLabel(row.cells[d.date]) }}
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div class="muted mt8">
        绿色 = 可约；蓝色 = 已被预约（不可停用）；灰色 = 停用。点击单元格切换「停用 / 恢复」。
      </div>
    </div>

    <el-dialog v-model="dialog" title="批量设置可约时段" width="560px">
      <el-form label-width="96px">
        <el-form-item label="技师" required>
          <el-select v-model="batch.therapistId" placeholder="选择技师" style="width: 100%">
            <el-option v-for="t in therapists" :key="t.id" :label="t.name" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="起始日期" required>
          <el-date-picker v-model="batch.startDate" type="date" value-format="YYYY-MM-DD"
                          placeholder="选择开始日期" style="width: 100%" />
        </el-form-item>
        <el-form-item label="连续天数">
          <el-input-number v-model="batch.days" :min="1" :max="14" />
          <span class="muted" style="margin-left: 8px">天（上限 14）</span>
        </el-form-item>
        <el-form-item label="时段" required>
          <el-checkbox-group v-model="batch.slots">
            <el-checkbox v-for="s in slotOptions" :key="s" :value="s" :label="s" />
          </el-checkbox-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doBatch">生成排班</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { scheduleBatch, scheduleStatus, scheduleWeek, therapistOptions } from '../api'

const route = useRoute()
const therapists = ref([])
const therapistId = ref(null)
const week = ref({ startDate: '', endDate: '', therapistName: '', bookableCount: 0, bookedCount: 0, days: {} })
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)

const slotOptions = ['09:00-10:00', '10:00-11:00', '11:00-12:00', '13:30-14:30', '14:30-15:30', '15:30-16:30', '16:30-17:30']
const batch = reactive({ therapistId: null, startDate: today(), days: 7, slots: [...slotOptions] })

function today() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const dateCols = computed(() => {
  const days = week.value.days || {}
  return Object.keys(days).map((date) => {
    const d = new Date(date + 'T00:00:00')
    const wd = ['日', '一', '二', '三', '四', '五', '六'][d.getDay()]
    return { date, label: `${date.slice(5)} 周${wd}` }
  })
})

/** 把「按日期分组」压平成「时段行 × 日期列」 */
const matrix = computed(() => {
  const days = week.value.days || {}
  const bySlot = {}
  Object.keys(days).forEach((date) => {
    ;(days[date] || []).forEach((s) => {
      const key = String(s.startTime).slice(0, 5) + '-' + String(s.endTime).slice(0, 5)
      if (!bySlot[key]) bySlot[key] = { slot: key, cells: {} }
      bySlot[key].cells[date] = s
    })
  })
  // 没有排班的时段也占一行，便于看出空缺
  slotOptions.forEach((s) => {
    if (!bySlot[s]) bySlot[s] = { slot: s, cells: {} }
  })
  return Object.values(bySlot).sort((a, b) => a.slot.localeCompare(b.slot))
})

function statusCls(s) {
  if (!s) return 'none'
  if (s.status === 1) return 'booked'
  if (s.status === 3) return 'off'
  return 'open'
}

function statusLabel(s) {
  if (!s) return '未排班'
  return { 0: '可约', 1: '已约', 2: '已锁', 3: '停用' }[s.status] || '—'
}

async function load() {
  if (!therapistId.value) return
  loading.value = true
  try {
    const res = await scheduleWeek(therapistId.value, batch.startDate)
    week.value = res.data
  } finally {
    loading.value = false
  }
}

async function toggleCell(s) {
  if (!s) {
    ElMessage.info('该时段尚未排班，请用「批量设时段」生成')
    return
  }
  if (s.status === 1) {
    ElMessage.warning('该时段已被预约，请先改约或取消后再停用')
    return
  }
  const next = s.status === 3 ? 0 : 3
  const label = next === 3 ? '停用' : '恢复'
  await ElMessageBox.confirm(`确认${label} ${s.workDate} ${statusLabel(s)} 的时段？`, '调整时段', { type: 'warning' })
  await scheduleStatus(s.id, next)
  ElMessage.success(`已${label}`)
  load()
}

async function doBatch() {
  if (!batch.therapistId) {
    ElMessage.warning('请选择技师')
    return
  }
  if (!batch.slots.length) {
    ElMessage.warning('请至少选择一个时段')
    return
  }
  saving.value = true
  try {
    const res = await scheduleBatch({ ...batch })
    ElMessage.success(res.data.message || '已生成')
    dialog.value = false
    therapistId.value = batch.therapistId
    await load()
  } finally {
    saving.value = false
  }
}

async function copyLastWeek() {
  batch.therapistId = therapistId.value
  batch.startDate = nextMonday()
  batch.days = 7
  dialog.value = true
  ElMessage.info('已填入下周起始日期，确认后生成')
}

function nextMonday() {
  const d = new Date()
  const add = (8 - d.getDay()) % 7 || 7
  d.setDate(d.getDate() + add)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

onMounted(async () => {
  const res = await therapistOptions()
  therapists.value = res.data || []
  therapistId.value = route.query.therapistId ? Number(route.query.therapistId) : therapists.value[0]?.id
  batch.therapistId = therapistId.value
  await load()
})
</script>

<style scoped>
.cell-slot {
  text-align: center; font-size: 12px; padding: 5px 0; border-radius: 6px; cursor: pointer;
  border: 1px solid transparent;
}
.cell-slot.open { background: var(--green-100); color: var(--green-800); border-color: #cbe2d7; }
.cell-slot.booked { background: #e4edf4; color: var(--blue); border-color: #cfe0ea; }
.cell-slot.off { background: #efece3; color: var(--ink-3); border-style: dashed; border-color: var(--line); }
.cell-slot.none { color: #c9c4b6; border: 1px dashed #e6e0d2; }
</style>
