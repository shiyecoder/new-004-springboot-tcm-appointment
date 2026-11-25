<template>
  <div>
    <div class="page-head">
      <div>
        <h2>我的预约</h2>
        <p>待服务的预约可改约或取消；开始前 2 小时内取消会记为爽约</p>
      </div>
      <div class="right">
        <el-button type="primary" @click="router.push('/portal/book')">+ 新预约</el-button>
      </div>
    </div>

    <div class="chips mb14">
      <span class="chip" :class="{ on: status === null }" @click="setStatus(null)">全部</span>
      <span v-for="(v, k) in APPOINT_STATUS" :key="k" class="chip"
            :class="{ on: status === Number(k) }" @click="setStatus(Number(k))">{{ v.text }}</span>
    </div>

    <div v-loading="loading">
      <div class="ap" v-for="a in rows" :key="a.id">
        <div class="left">
          <div class="no">{{ a.appointNo }}</div>
          <div class="when">{{ fmtDate(a.appointDate) }} · {{ a.slotText || '—' }}</div>
        </div>
        <div class="mid">
          <h4>{{ a.itemName || '—' }}</h4>
          <div class="muted">
            技师 {{ a.therapistName || '—' }}
            <template v-if="a.itemDuration"> · {{ a.itemDuration }} 分钟</template>
            <template v-if="a.cardNo"> · 卡号 {{ a.cardNo }}</template>
          </div>
          <div class="remark" v-if="a.remark">{{ a.remark }}</div>
        </div>
        <div class="right">
          <span class="tag" :class="APPOINT_STATUS[a.status]?.cls">{{ APPOINT_STATUS[a.status]?.text }}</span>
          <div class="ops" v-if="a.status === 0">
            <el-button size="small" @click="openMove(a)">改约</el-button>
            <el-button size="small" type="danger" plain @click="doCancel(a)">取消</el-button>
          </div>
        </div>
      </div>
      <el-empty v-if="!loading && !rows.length" description="还没有预约记录，去挑个项目吧">
        <el-button type="primary" @click="router.push('/portal/book')">在线预约</el-button>
      </el-empty>
    </div>

    <el-dialog v-model="moveDialog" title="改约" width="560px">
      <div class="move-head">
        <span class="tag tag-blue">{{ moving?.appointNo }}</span>
        <span class="muted">{{ moving?.itemName }} · 技师 {{ moving?.therapistName }}</span>
      </div>
      <div class="row" style="align-items: center; margin-bottom: 12px">
        <span class="muted">改到日期</span>
        <el-date-picker v-model="moveDate" type="date" value-format="YYYY-MM-DD" :clearable="false"
                        style="width: 170px" @change="loadMoveSlots" />
      </div>
      <div class="slots">
        <div class="slot" v-for="s in moveSlots" :key="s.id"
             :class="{ off: s.status !== 0 || s.id === moving?.scheduleId, on: moveScheduleId === s.id }"
             @click="pickMoveSlot(s)">
          {{ fmtClock(s.startTime) }} - {{ fmtClock(s.endTime) }}
          <small>{{ s.id === moving?.scheduleId ? '当前时段' : (SCHEDULE_STATUS[s.status]?.text || '—') }}</small>
        </div>
      </div>
      <el-empty v-if="!moveSlots.length" description="当日无排班" :image-size="70" />
      <template #footer>
        <el-button @click="moveDialog = false">取消</el-button>
        <el-button type="primary" :disabled="!moveScheduleId" :loading="saving" @click="doMove">确认改约</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { appointCancel, appointMy, appointReschedule, scheduleSlots } from '../../api'
import { APPOINT_STATUS, fmtClock, fmtDate, SCHEDULE_STATUS } from '../../utils/format'

const router = useRouter()
const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const status = ref(null)
const moveDialog = ref(false)
const moving = ref(null)
const moveDate = ref(todayPlus(1))
const moveSlots = ref([])
const moveScheduleId = ref(null)

function todayPlus(n) {
  const d = new Date()
  d.setDate(d.getDate() + n)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

async function load() {
  loading.value = true
  try {
    const res = await appointMy(status.value === null ? {} : { status: status.value })
    rows.value = res.data || []
  } finally {
    loading.value = false
  }
}

function setStatus(v) {
  status.value = v
  load()
}

async function doCancel(a) {
  const { value } = await ElMessageBox.prompt('请填写取消原因（2 小时内取消将记为爽约并扣减 1 次）', '取消预约', {
    inputPlaceholder: '如：临时有事',
    confirmButtonText: '确认取消',
    cancelButtonText: '再想想'
  })
  const res = await appointCancel(a.id, { reason: value || '' })
  if (res.data && res.data.late) {
    ElMessage.warning('已取消，因临近开始时间记为爽约')
  } else {
    ElMessage.success('已取消，时段已释放')
  }
  load()
}

async function openMove(a) {
  moving.value = a
  moveScheduleId.value = null
  moveDate.value = todayPlus(1)
  moveDialog.value = true
  await loadMoveSlots()
}

async function loadMoveSlots() {
  if (!moving.value) return
  const res = await scheduleSlots(moving.value.therapistId, moveDate.value)
  moveSlots.value = res.data || []
  moveScheduleId.value = null
}

function pickMoveSlot(s) {
  if (s.status !== 0) return
  moveScheduleId.value = s.id
}

async function doMove() {
  saving.value = true
  try {
    await appointReschedule(moving.value.id, { scheduleId: moveScheduleId.value })
    ElMessage.success('改约成功')
    moveDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.mb14 { margin-bottom: 14px; }
.ap {
  display: flex; align-items: center; gap: 18px; background: var(--paper-2);
  border: 1px solid var(--line); border-radius: var(--radius); padding: 15px 18px; margin-bottom: 12px;
}
.ap .left { width: 210px; border-right: 1px dashed var(--line); padding-right: 16px; }
.ap .no { font-family: ui-monospace, Menlo, monospace; font-size: 12.5px; color: var(--green-700); }
.ap .when { font-size: 13px; margin-top: 5px; font-weight: 600; }
.ap .mid { flex: 1; min-width: 0; }
.ap .mid h4 { margin: 0 0 4px; font-size: 14.5px; }
.ap .remark { font-size: 12px; color: var(--ink-2); margin-top: 6px; background: #f3eee1; padding: 4px 8px; border-radius: 5px; display: inline-block; }
.ap .right { display: flex; flex-direction: column; align-items: flex-end; gap: 8px; }
.ap .ops { display: flex; gap: 6px; }
.move-head { display: flex; align-items: center; gap: 10px; margin-bottom: 14px; }
</style>
