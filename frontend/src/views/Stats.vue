<template>
  <div>
    <div class="page-head">
      <div>
        <h2>统计报表</h2>
        <p>技师上座率、项目销量、卡到期提醒</p>
      </div>
      <div class="right">
        <el-select v-model="days" class="w220" style="width: 160px" @change="loadExpiring">
          <el-option :label="'30 天内到期'" :value="30" />
          <el-option :label="'60 天内到期'" :value="60" />
          <el-option :label="'90 天内到期'" :value="90" />
        </el-select>
        <el-button @click="loadAll">刷新</el-button>
      </div>
    </div>

    <div class="grid g3">
      <div class="card">
        <div class="card-h"><h3>技师上座率</h3><span class="sub">本周已约 / 可约</span></div>
        <div class="bars" style="height: 110px">
          <div v-for="(o, i) in occupancy" :key="o.name" class="col">
            <div class="pct">{{ o.rate }}%</div>
            <div class="pair">
              <div class="b" :style="{ height: Math.max(o.rate, 3) + '%', background: i === 0 ? 'linear-gradient(180deg,#d8b64a,#b08c1c)' : '' }" />
            </div>
            <div class="x">{{ o.name }}</div>
          </div>
          <div v-if="!occupancy.length" class="muted">暂无数据</div>
        </div>
        <div class="muted mt8">星级：{{ occupancy.map((o) => Number(o.star).toFixed(1)).join(' / ') || '—' }}</div>
      </div>

      <div class="card">
        <div class="card-h"><h3>项目销量 TOP</h3><span class="sub">本月核销</span></div>
        <table class="mini-table">
          <tbody>
            <tr v-for="s in sales.slice(0, 5)" :key="s.itemId">
              <td>{{ s.name }}</td>
              <td class="r">{{ s.times }} 次</td>
              <td class="r muted">¥{{ fmtMoney(s.amount) }}</td>
            </tr>
            <tr v-if="!sales.length"><td class="muted">本月暂无核销</td></tr>
          </tbody>
        </table>
      </div>

      <div class="card">
        <div class="card-h">
          <h3>{{ days }} 天内到期</h3>
          <span class="tag tag-gold">{{ expiring.length }} 张</span>
        </div>
        <table class="mini-table">
          <tbody>
            <tr v-for="e in expiring.slice(0, 5)" :key="e.cardNo">
              <td>{{ e.customerName }}</td>
              <td class="muted">剩 {{ e.remainTimes }} 次</td>
              <td class="r">{{ e.expireDate }}</td>
            </tr>
            <tr v-if="!expiring.length"><td class="muted">没有临期卡</td></tr>
          </tbody>
        </table>
        <el-button size="small" class="mt8" :disabled="!expiring.length" @click="notify">
          批量推送续卡提醒
        </el-button>
      </div>
    </div>

    <div class="grid g3 mt14">
      <div class="card chart-main">
        <div class="card-h"><h3>近 6 个月核销营收</h3><span class="sub">单位：元</span></div>
        <div class="bars" style="height: 120px">
          <div v-for="m in monthly" :key="m.month" class="col">
            <div class="pct">{{ Math.round(Number(m.revenue)) }}</div>
            <div class="pair">
              <div class="b" :style="{ height: barH(m.revenue) }" :title="'营收 ' + fmtMoney(m.revenue) + ' / ' + m.count + ' 次'" />
            </div>
            <div class="x">{{ m.month }}</div>
          </div>
        </div>
      </div>
      <div class="card">
        <div class="card-h"><h3>项目分类占比</h3><span class="sub">本月核销</span></div>
        <div class="donut-wrap">
          <div class="donut" :style="{ background: donutBg }">
            <div class="donut-c"><div><b>{{ catTotal }}</b><small>核销次数</small></div></div>
          </div>
          <div class="legend">
            <div v-for="(c, i) in categories" :key="c.name">
              <i :style="{ background: colors[i % colors.length] }" />{{ c.name }} {{ c.percent }}%
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="card mt14">
      <div class="card-h"><h3>项目销量明细</h3><span class="sub">本月核销次数与金额</span></div>
      <el-table :data="sales" size="small">
        <el-table-column prop="name" label="项目" min-width="160" />
        <el-table-column prop="category" label="分类" min-width="90" />
        <el-table-column prop="times" label="核销次数" min-width="100" align="right" />
        <el-table-column label="核销金额" min-width="120" align="right">
          <template #default="{ row }">¥ {{ fmtMoney(row.amount) }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { statDashboard, statExpiring, statItemSales, statOccupancy } from '../api'
import { fmtMoney } from '../utils/format'

const occupancy = ref([])
const sales = ref([])
const expiring = ref([])
const monthly = ref([])
const categories = ref([])
const days = ref(30)
const colors = ['#1f6f5c', '#c9a227', '#8aa79c', '#b5453b', '#3d6b8f']

const maxMonthly = computed(() => Math.max(...monthly.value.map((m) => Number(m.revenue) || 0), 1))
const catTotal = computed(() => categories.value.reduce((a, c) => a + (Number(c.value) || 0), 0))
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

/** 图表柱子高度：按当月最大值归一，最小 3% 保证可见 */
function barH(v) {
  return Math.max((Number(v) || 0) / maxMonthly.value * 100, 3) + '%'
}

async function loadTrend() {
  const res = await statDashboard()
  monthly.value = res.data.monthly || []
  categories.value = res.data.categories || []
}

async function loadOccupancy() {
  const res = await statOccupancy()
  occupancy.value = res.data || []
}

async function loadSales() {
  const res = await statItemSales()
  sales.value = res.data || []
}

async function loadExpiring() {
  const res = await statExpiring(days.value)
  expiring.value = res.data || []
}

function loadAll() {
  loadOccupancy()
  loadSales()
  loadExpiring()
  loadTrend()
}

function notify() {
  ElMessage.success(`已向 ${expiring.value.length} 位顾客推送续卡提醒（演示环境仅提示，不实际发短信）`)
}

onMounted(loadAll)
</script>

<style scoped>
.mini-table { width: 100%; border-collapse: collapse; }
.mini-table td { padding: 9px 0; border-bottom: 1px solid #f0ebdf; font-size: 13px; }
.mini-table tr:last-child td { border-bottom: 0; }
.mini-table .r { text-align: right; }
.pct { font-size: 11px; color: var(--ink-2); font-variant-numeric: tabular-nums; }
.chart-main { grid-column: span 2; }
.donut-wrap { display: flex; align-items: center; gap: 16px; }
</style>
