<template>
  <div>
    <div class="page-head">
      <div>
        <h2>在线预约</h2>
        <p>四步完成：选项目 → 选技师 → 挑时段 → 确认下单；同一技师同一时段仅可被一人占用</p>
      </div>
    </div>

    <div class="steps">
      <div class="step" data-n="1" :class="{ on: step === 1 }">选择项目</div>
      <div class="step" data-n="2" :class="{ on: step === 2 }">选择技师</div>
      <div class="step" data-n="3" :class="{ on: step === 3 }">选择时段</div>
      <div class="step" data-n="4" :class="{ on: step === 4 }">确认下单</div>
    </div>

    <!-- 第一步：项目 -->
    <div class="card" v-show="step === 1">
      <div class="card-h">
        <h3>理疗项目</h3>
        <span class="sub">单价与时长以馆内公示为准</span>
      </div>
      <div class="pick-grid">
        <div class="pick" v-for="it in items" :key="it.id"
             :class="{ on: form.itemId === it.id }" @click="pickItem(it)">
          <img :src="it.coverUrl || it.cover || '/uploads/seed/item/01.jpg'" :alt="it.name" />
          <div class="pb">
            <h4>{{ it.name }}</h4>
            <div class="muted">{{ it.category }} · {{ it.duration }} 分钟</div>
            <div class="p">¥ {{ fmtMoney(it.price) }}</div>
          </div>
        </div>
      </div>
      <div class="foot">
        <el-button type="primary" :disabled="!form.itemId" @click="step = 2">下一步：选技师</el-button>
      </div>
    </div>

    <!-- 第二步：技师 -->
    <div class="card" v-show="step === 2">
      <div class="card-h">
        <h3>可服务技师</h3>
        <span class="sub">已按擅长项目过滤</span>
      </div>
      <div class="pick-grid">
        <div class="pick tp" v-for="t in therapists" :key="t.id"
             :class="{ on: form.therapistId === t.id }" @click="pickTherapist(t)">
          <img :src="t.avatar || '/uploads/seed/therapist/01.jpg'" :alt="t.name" />
          <div class="pb">
            <h4>{{ t.name }}</h4>
            <div class="muted">★ {{ t.star ?? '5.0' }}</div>
            <div class="intro">{{ t.intro || '手法沉稳，擅长调理颈肩腰腿' }}</div>
          </div>
        </div>
      </div>
      <el-empty v-if="!therapists.length" description="该项目暂无匹配技师，请换个项目" />
      <div class="foot">
        <el-button @click="step = 1">上一步</el-button>
        <el-button type="primary" :disabled="!form.therapistId" @click="toSlots">下一步：选时段</el-button>
      </div>
    </div>

    <!-- 第三步：时段 -->
    <div class="card" v-show="step === 3">
      <div class="card-h">
        <h3>选择时段</h3>
        <span class="sub">灰色为已被占用或停用</span>
        <div class="right">
          <el-date-picker v-model="date" type="date" value-format="YYYY-MM-DD" :clearable="false"
                          placeholder="选择日期" style="width: 160px" @change="loadSlots" />
        </div>
      </div>
      <div class="slots" v-loading="slotLoading">
        <div class="slot" v-for="s in slots" :key="s.id"
             :class="{ off: s.status !== 0, on: form.scheduleId === s.id }"
             @click="pickSlot(s)">
          {{ fmtClock(s.startTime) }} - {{ fmtClock(s.endTime) }}
          <small>{{ SCHEDULE_STATUS[s.status]?.text || '—' }}</small>
        </div>
      </div>
      <el-empty v-if="!slotLoading && !slots.length" description="该技师当日无排班，请换一天" />
      <div class="foot">
        <el-button @click="step = 2">上一步</el-button>
        <el-button type="primary" :disabled="!form.scheduleId" @click="step = 4">下一步：确认</el-button>
      </div>
    </div>

    <!-- 第四步：确认 -->
    <div class="card" v-show="step === 4">
      <div class="card-h">
        <h3>确认预约信息</h3>
        <span class="sub">下单后可在「我的预约」取消或改约</span>
      </div>
      <div class="confirm">
        <div class="line"><span>项目</span><b>{{ itemName }}</b></div>
        <div class="line"><span>技师</span><b>{{ therapistName }}</b></div>
        <div class="line"><span>时间</span><b>{{ form.date }} {{ slotText }}</b></div>
        <div class="line"><span>单次价格</span><b class="price">¥ {{ fmtMoney(itemPrice) }}</b></div>
        <div class="line">
          <span>使用疗程卡</span>
          <el-select v-model="form.cardId" clearable placeholder="不使用（到店付款）" style="width: 300px">
            <el-option v-for="c in usableCards" :key="c.id"
                       :label="`${c.cardNo} · 余 ${c.remainTimes} 次 · 至 ${fmtDate(c.expireDate)}`"
                       :value="c.id" />
          </el-select>
        </div>
        <div class="line"><span>备注</span>
          <el-input v-model="form.remark" placeholder="如：颈肩不适，希望加时 10 分钟" style="width: 300px" />
        </div>
        <p class="muted mt8">
          提示：开始前 2 小时内取消将记为爽约并扣减 1 次；疗程卡过期不可核销，可申请延期一次。
        </p>
      </div>
      <div class="foot">
        <el-button @click="step = 3">上一步</el-button>
        <el-button type="primary" :loading="saving" @click="submit">确认预约</el-button>
      </div>
    </div>

    <el-result v-if="done" icon="success" title="预约成功"
               :sub-title="`预约单号 ${done.appointNo}，请按预约时间到店`">
      <template #extra>
        <el-button type="primary" @click="router.push('/portal/orders')">查看我的预约</el-button>
        <el-button @click="resetAll">再约一单</el-button>
      </template>
    </el-result>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { appointCreate, cardMy, itemList, scheduleSlots, therapistAvailable } from '../../api'
import { fmtClock, fmtDate, fmtMoney, SCHEDULE_STATUS } from '../../utils/format'

const route = useRoute()
const router = useRouter()
const items = ref([])
const therapists = ref([])
const slots = ref([])
const myCards = ref([])
const step = ref(1)
const date = ref(todayPlus(1))
const slotLoading = ref(false)
const saving = ref(false)
const done = ref(null)

const form = reactive({ itemId: null, itemName: '', itemPrice: 0, therapistId: null, therapistName: '', scheduleId: null, slotText: '', date: '', cardId: null, remark: '' })

const itemName = computed(() => form.itemName)
const therapistName = computed(() => form.therapistName)
const itemPrice = computed(() => form.itemPrice)
const slotText = computed(() => form.slotText)
// 只显示与本项目匹配、仍然有效的卡
const usableCards = computed(() => myCards.value.filter(c => c.itemId === form.itemId && c.status === 1))

function todayPlus(n) {
  const d = new Date()
  d.setDate(d.getDate() + n)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

async function loadBase() {
  const [a, c] = await Promise.all([itemList({ status: 1 }), cardMy({ status: 1 })])
  items.value = a.data || []
  myCards.value = c.data || []
  const pre = Number(route.query.itemId)
  if (pre) {
    const it = items.value.find(x => x.id === pre)
    if (it) pickItem(it)
  }
}

async function pickItem(it) {
  form.itemId = it.id
  form.itemName = it.name
  form.itemPrice = it.price
  form.therapistId = null
  form.scheduleId = null
  form.cardId = null
  const res = await therapistAvailable(it.id)
  therapists.value = res.data || []
}

function pickTherapist(t) {
  form.therapistId = t.id
  form.therapistName = t.name
  form.scheduleId = null
}

async function toSlots() {
  await loadSlots()
  step.value = 3
}

async function loadSlots() {
  if (!form.therapistId) return
  slotLoading.value = true
  try {
    const res = await scheduleSlots(form.therapistId, date.value)
    slots.value = res.data || []
  } finally {
    slotLoading.value = false
  }
}

function pickSlot(s) {
  if (s.status !== 0) {
    ElMessage.warning('该时段不可预约')
    return
  }
  form.scheduleId = s.id
  form.date = s.workDate
  form.slotText = `${fmtClock(s.startTime)} - ${fmtClock(s.endTime)}`
}

async function submit() {
  saving.value = true
  try {
    const res = await appointCreate({
      itemId: form.itemId,
      therapistId: form.therapistId,
      scheduleId: form.scheduleId,
      cardId: form.cardId || null,
      remark: form.remark || null
    })
    done.value = res.data
    step.value = 0
    ElMessage.success('预约成功')
  } finally {
    saving.value = false
  }
}

function resetAll() {
  done.value = null
  Object.assign(form, { itemId: null, itemName: '', itemPrice: 0, therapistId: null, therapistName: '', scheduleId: null, slotText: '', date: '', cardId: null, remark: '' })
  step.value = 1
}

onMounted(loadBase)
</script>

<style scoped>
.pick-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; }
.pick {
  border: 1px solid var(--line); border-radius: var(--radius); overflow: hidden;
  cursor: pointer; transition: all .16s; background: #fff;
}
.pick:hover { border-color: var(--green-600); }
.pick.on { border-color: var(--green-700); box-shadow: 0 0 0 2px rgba(31, 111, 92, .14); }
.pick img { width: 100%; height: 120px; object-fit: cover; display: block; background: var(--green-100); }
.pick .pb { padding: 10px 12px 12px; }
.pick h4 { margin: 0 0 3px; font-size: 14px; }
.pick .p { color: var(--red); font-weight: 600; font-size: 15px; margin-top: 6px; }
.pick.tp { display: flex; align-items: center; gap: 12px; padding: 12px; }
.pick.tp img { width: 60px; height: 60px; border-radius: 50%; height: 60px; }
.pick.tp .intro { font-size: 12px; color: var(--ink-2); margin-top: 4px; }
.foot { display: flex; justify-content: flex-end; gap: 10px; margin-top: 16px; padding-top: 14px; border-top: 1px dashed var(--line); }
.confirm { max-width: 620px; }
.confirm .line { display: flex; align-items: center; gap: 16px; padding: 11px 0; border-bottom: 1px dashed var(--line); font-size: 13px; }
.confirm .line > span:first-child { width: 92px; color: var(--ink-2); }
.confirm .price { color: var(--red); font-size: 16px; }
</style>
