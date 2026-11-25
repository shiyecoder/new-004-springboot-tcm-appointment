<template>
  <div class="dash">
    <div class="page-head">
      <div>
        <h2>经营看板</h2>
        <p>{{ today }} · 今日待服务 {{ todos.todayPending }} 单，卡到期提醒 {{ todos.expiringCards }} 张</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
        <el-button type="primary" @click="router.push('/appointments')">新建预约</el-button>
      </div>
    </div>

    <div class="grid g4">
      <div class="card kpi">
        <div class="ico">¥</div>
        <div>
          <div class="v">{{ fmtMoney(kpi.monthRevenue) }}</div>
          <div class="l">本月营收（元）</div>
          <div class="d">购卡 + 单次核销</div>
        </div>
      </div>
      <div class="card kpi">
        <div class="ico">约</div>
        <div>
          <div class="v">{{ kpi.monthAppointments || 0 }}</div>
          <div class="l">本月预约单</div>
          <div class="d">今日待服务 {{ todos.todayPending }} 单</div>
        </div>
      </div>
      <div class="card kpi">
        <div class="ico">卡</div>
        <div>
          <div class="v">{{ kpi.activeCards || 0 }}</div>
          <div class="l">在售疗程卡</div>
          <div class="d">{{ todos.expiringCards }} 张 30 天内到期</div>
        </div>
      </div>
      <div class="card kpi">
        <div class="ico">★</div>
        <div>
          <div class="v">{{ kpi.avgStar || '0.00' }}</div>
          <div class="l">技师平均星级</div>
          <div class="d">在岗 {{ kpi.therapistCount || 0 }} 位</div>
        </div>
      </div>
    </div>

    <div class="grid g3 mt14">
      <div class="card chart-main">
        <div class="card-h">
          <h3>近 7 日营收与核销</h3>
          <span class="sub">柱高按当日营收归一</span>
          <div class="right">
            <span class="tag tag-green">营收</span><span class="tag tag-gold">核销</span>
          </div>
        </div>
        <div class="bars">
          <div v-for="(d, i) in dates" :key="d" class="col">
            <div class="pair">
              <div class="b" :style="{ height: barH(revenue[i], maxRevenue) }" :title="'营收 ' + fmtMoney(revenue[i])" />
              <div class="b gold" :style="{ height: barH(checkins[i], maxCheckin) }" :title="'核销 ' + checkins[i] + ' 次'" />
            </div>
            <div class="x">{{ d }}</div>
          </div>
        </div>
      </div>

      <div class="card">
        <div class="card-h"><h3>项目分类占比</h3><span class="sub">本月核销</span></div>
        <div class="donut-wrap">
          <div class="donut" :style="{ background: donutBg }">
            <div class="donut-c">
              <div><b>{{ topPercent }}%</b><small>{{ topName }}</small></div>
            </div>
          </div>
          <div class="legend">
            <div v-for="(c, i) in categories" :key="c.name">
              <i :style="{ background: colors[i % colors.length] }" />{{ c.name }} {{ c.percent }}%
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="grid g3 mt14">
      <div class="card">
        <div class="card-h"><h3>技师上座率</h3><span class="sub">本周已约 / 可约</span></div>
        <div class="rank">
          <div v-for="(o, i) in occupancy" :key="o.name" class="rank-row">
            <span class="name">{{ o.name }}</span>
            <div class="track"><i :style="{ width: Math.min(o.rate, 100) + '%', background: i === 0 ? 'var(--gold-500)' : 'var(--green-700)' }" /></div>
            <span class="num">{{ o.rate }}%</span>
          </div>
          <div v-if="!occupancy.length" class="muted">暂无排班数据</div>
        </div>
      </div>

      <div class="card">
        <div class="card-h"><h3>今日时段占用</h3><span class="sub">每技师前 3 个时段</span></div>
        <div class="slots-mini">
          <div v-for="(s, i) in todaySlots" :key="i" class="slot"
               :class="s.status === 0 ? 'on' : 'off'">
            {{ s.time }}<small>{{ s.therapist }} · {{ slotText(s.status) }}</small>
          </div>
          <div v-if="!todaySlots.length" class="muted">今日暂无排班</div>
        </div>
      </div>

      <div class="card">
        <div class="card-h"><h3>待办提醒</h3><span class="tag tag-red">{{ todoCount }}</span></div>

        <table class="mini-table">
          <tbody>
            <tr><td>退卡申请待审批</td><td class="r"><span class="tag tag-red">{{ todos.pendingRefund }} 条</span></td></tr>
            <tr><td>30 天内到期疗程卡</td><td class="r"><span class="tag tag-gold">{{ todos.expiringCards }} 张</span></td></tr>
            <tr><td>今日待服务预约</td><td class="r"><span class="tag tag-green">{{ todos.todayPending }} 单</span></td></tr>
            <tr><td>昨日爽约待处理</td><td class="r"><span class="tag tag-gray">{{ todos.yesterdayAbsent }} 单</span></td></tr>
          </tbody>
        </table>
      </div>
    </div>

    <div class="grid g3 mt14">
      <div class="card chart-main">
        <div class="card-h"><h3>近 6 个月核销营收</h3><span class="sub">单位：元 · 按服务时间归月</span></div>
        <div class="bars">
          <div v-for="m in monthly" :key="m.month" class="col">
            <div class="pair">
              <div class="b" :style="{ height: barH(m.revenue, maxMonthly) }"
                   :title="'营收 ' + fmtMoney(m.revenue) + ' / ' + m.count + ' 次'" />
            </div>
            <div class="x">{{ m.month }}</div>
          </div>
        </div>
      </div>
      <div class="card">
        <div class="card-h"><h3>疗程卡状态分布</h3><span class="sub">共 {{ cardTotal }} 张</span></div>
        <div class="donut-wrap">
          <div class="donut" :style="{ background: cardDonutBg }">
            <div class="donut-c"><div><b>{{ cardTotal }}</b><small>疗程卡</small></div></div>
          </div>
          <div class="legend">
            <div v-for="(c, i) in cardStats" :key="c.name">
              <i :style="{ background: cardColors[i % cardColors.length] }" />{{ c.name }} {{ c.value }}
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { statDashboard } from '../api'
import { fmtMoney } from '../utils/format'

const router = useRouter()
const kpi = ref({})
const dates = ref([])
const revenue = ref([])
const checkins = ref([])
const categories = ref([])
const occupancy = ref([])
const todaySlots = ref([])
const todos = ref({ pendingRefund: 0, expiringCards: 0, todayPending: 0, yesterdayAbsent: 0 })
const monthly = ref([])
const cardStats = ref([])
const colors = ['#1f6f5c', '#c9a227', '#8aa79c', '#b5453b', '#3d6b8f']
const cardColors = ['#1f6f5c', '#8aa79c', '#b5453b', '#9a9a90', '#c9a227']

const today = new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' })
const maxRevenue = computed(() => Math.max(...revenue.value.map(Number), 1))
const maxCheckin = computed(() => Math.max(...checkins.value.map(Number), 1))
const todoCount = computed(() => (todos.value.pendingRefund || 0) + (todos.value.expiringCards || 0))
const maxMonthly = computed(() => Math.max(...monthly.value.map((m) => Number(m.revenue) || 0), 1))
const cardTotal = computed(() => cardStats.value.reduce((a, c) => a + (Number(c.value) || 0), 0))
const cardDonutBg = computed(() => {
  const total = cardTotal.value
  if (!total) return 'conic-gradient(#e4efe9 0 100%)'
  let acc = 0
  const parts = cardStats.value.filter((c) => Number(c.value) > 0).map((c, i) => {
    const from = acc
    acc += (Number(c.value) / total) * 100
    return `${cardColors[i % cardColors.length]} ${from}% ${acc}%`
  })
  return `conic-gradient(${parts.join(',')})`
})
const topPercent = computed(() => categories.value[0]?.percent ?? 0)
const topName = computed(() => categories.value[0]?.name ?? '暂无')

const donutBg = computed(() => {
  const list = categories.value
  if (!list.length) return 'conic-gradient(#e4efe9 0 100%)'
  let acc = 0
  const parts = list.map((c, i) => {
    const from = acc
    acc += Number(c.percent) || 0
    return `${colors[i % colors.length]} ${from}% ${acc}%`
  })
  return `conic-gradient(${parts.join(',')})`
})

function barH(v, max) {
  const pct = Math.max((Number(v) || 0) / max * 100, 3)
  return pct + '%'
}

function slotText(s) {
  return { 0: '可约', 1: '已约', 2: '已锁', 3: '停用' }[s] || '—'
}

async function load() {
  try {
    const res = await statDashboard()
    const d = res.data
    kpi.value = d.kpi || {}
    dates.value = d.dates || []
    revenue.value = d.revenue || []
    checkins.value = d.checkins || []
    categories.value = d.categories || []
    occupancy.value = d.occupancy || []
    todaySlots.value = d.todaySlots || []
    todos.value = d.todos || todos.value
    monthly.value = d.monthly || []
    cardStats.value = d.cardStats || []
  } catch (e) {
    // 拦截器已提示
  }
}

onMounted(load)
</script>

<style scoped>
/* 看板整页控制在一屏内：KPI 64 + 图表区自适应 */
.dash { display: flex; flex-direction: column; min-height: calc(100vh - 132px); }
.chart-main { grid-column: span 2; }
.donut-wrap { display: flex; align-items: center; gap: 18px; }
.slots-mini { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; }
.slots-mini .slot { font-size: 12px; padding: 7px 4px; }
.rank { display: flex; flex-direction: column; gap: 10px; }
.rank-row { display: flex; align-items: center; gap: 8px; font-size: 12.5px; }
.rank-row .name { width: 56px; color: var(--ink-2); }
.rank-row .track { flex: 1; height: 8px; background: #eee9dc; border-radius: 4px; overflow: hidden; }
.rank-row .track i { display: block; height: 100%; border-radius: 4px; }
.rank-row .num { width: 38px; text-align: right; font-variant-numeric: tabular-nums; }
.mini-table { width: 100%; border-collapse: collapse; }
.mini-table td { padding: 10px 0; border-bottom: 1px solid #f0ebdf; font-size: 13px; }
.mini-table tr:last-child td { border-bottom: 0; }
.mini-table .r { text-align: right; }
</style>
