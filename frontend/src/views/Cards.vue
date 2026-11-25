<template>
  <div>
    <div class="page-head">
      <div>
        <h2>疗程卡</h2>
        <p>预付次卡台账；退卡按「剩余次数 × 单次价 × 0.8」折算，需馆长审批</p>
      </div>
      <div class="right">
        <el-button type="warning" @click="openSell">+ 售卡</el-button>
      </div>
    </div>

    <div class="filter-bar">
      <span class="label">状态</span>
      <el-select v-model="query.status" clearable placeholder="全部状态" class="w220">
        <el-option v-for="(v, k) in CARD_STATUS" :key="k" :label="v.text" :value="Number(k)" />
      </el-select>
      <span class="label">项目</span>
      <el-select v-model="query.itemId" clearable placeholder="全部项目" class="w220">
        <el-option v-for="i in items" :key="i.id" :label="i.name" :value="i.id" />
      </el-select>
      <el-input v-model="query.keyword" placeholder="卡号" class="w220" clearable @keyup.enter="reload" />
      <el-button type="primary" @click="reload">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <span style="margin-left:auto">
        <span class="tag tag-red">退卡待审 {{ pendingRefund }}</span>
      </span>
    </div>

    <div class="table-box">
      <el-table :data="rows" v-loading="loading" row-key="id">
        <el-table-column prop="cardNo" label="卡号" min-width="150" />
        <el-table-column label="持卡人" min-width="120">
          <template #default="{ row }">
            <div>{{ row.customerName || '—' }}</div>
            <div class="muted">{{ row.customerPhone || '' }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="itemName" label="适用项目" min-width="130" />
        <el-table-column label="次数" min-width="120">
          <template #default="{ row }">
            已用 {{ row.usedTimes }} / 共 {{ row.totalTimes }}（剩 {{ row.remainTimes }}）
          </template>
        </el-table-column>
        <el-table-column label="购卡金额" min-width="110" align="right">
          <template #default="{ row }">¥ {{ fmtMoney(row.amount) }}</template>
        </el-table-column>
        <el-table-column label="到期日" min-width="150">
          <template #default="{ row }">
            <div>{{ row.expireDate }}</div>
            <div class="muted">{{ expireText(row.expireDays) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="110">
          <template #default="{ row }">
            <span class="tag" :class="CARD_STATUS[row.status]?.cls">{{ CARD_STATUS[row.status]?.text }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="210" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">明细</el-button>
            <template v-if="row.status === 5 && isManager">
              <el-button link type="success" @click="approve(row, true)">通过</el-button>
              <el-button link type="danger" @click="approve(row, false)">驳回</el-button>
            </template>
            <el-button v-else-if="row.status === 1" link type="danger" @click="refund(row)">退卡</el-button>
            <el-button v-else-if="row.status === 3 && isManager" link type="warning" @click="extend(row)">延期</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                       v-model:current-page="query.page" v-model:page-size="query.size"
                       :page-sizes="[10, 20, 50]" @change="load" />
      </div>
    </div>

    <!-- 售卡 -->
    <el-dialog v-model="sellDialog" title="售卡" width="520px">
      <el-form label-width="88px">
        <el-form-item label="顾客" required>
          <el-select v-model="sellForm.customerId" filterable remote :remote-method="searchCustomer"
                     placeholder="输入姓名或手机号搜索" style="width: 100%">
            <el-option v-for="c in customers" :key="c.id" :label="`${c.name} · ${c.phone || ''}`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="适用项目" required>
          <el-select v-model="sellForm.itemId" placeholder="选择项目" style="width: 100%" @change="recalc">
            <el-option v-for="i in items" :key="i.id" :label="`${i.name} · ¥${fmtMoney(i.price)}/次`" :value="i.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="总次数" required>
          <el-input-number v-model="sellForm.totalTimes" :min="1" :max="50" @change="recalc" />
        </el-form-item>
        <el-form-item label="购卡金额" required>
          <el-input-number v-model="sellForm.amount" :min="0" :precision="2" :step="100" />
          <span class="muted" style="margin-left: 8px">默认按单次价 × 次数 × 0.85</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="sellDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doSell">确认售卡</el-button>
      </template>
    </el-dialog>

    <!-- 卡明细 -->
    <el-drawer v-model="detailDrawer" title="疗程卡明细" size="520px">
      <template v-if="detail">
        <div class="card">
          <div class="card-h"><h3>{{ detail.cardNo }}</h3>
            <span class="tag" :class="CARD_STATUS[detail.status]?.cls">{{ CARD_STATUS[detail.status]?.text }}</span>
          </div>
          <table class="kv">
            <tbody>
              <tr><td>持卡人</td><td>{{ detail.customerName }}</td></tr>
              <tr><td>适用项目</td><td>{{ detail.itemName }}</td></tr>
              <tr><td>次数</td><td>已用 {{ detail.usedTimes }} / 共 {{ detail.totalTimes }}（剩 {{ detail.remainTimes }}）</td></tr>
              <tr><td>金额</td><td>¥ {{ fmtMoney(detail.amount) }}</td></tr>
              <tr><td>到期日</td><td>{{ detail.expireDate }}（{{ expireText(detail.expireDays) }}）</td></tr>
              <tr v-if="detail.refundReason"><td>退卡原因</td><td>{{ detail.refundReason }}</td></tr>
            </tbody>
          </table>
        </div>
        <div class="card-h mt18"><h3>扣次记录</h3><span class="sub">来自服务记录</span></div>
        <el-table :data="cardRecords" size="small">
          <el-table-column prop="time" label="时间" width="160">
            <template #default="{ row }">{{ fmtMinute(row.time) }}</template>
          </el-table-column>
          <el-table-column prop="therapistName" label="技师" width="90" />
          <el-table-column label="扣次" width="70" align="right">
            <template #default="{ row }">-1</template>
          </el-table-column>
        </el-table>
        <div v-if="!cardRecords.length" class="muted mt8">该卡还没有扣次记录</div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  cardApprove, cardCreate, cardDetail, cardExtend, cardPage, cardRecords as apiCardRecords,
  cardRefund, itemList
} from '../api'
import request from '../api/request'
import { useUser } from '../store/user'
import { CARD_STATUS, expireText, fmtMinute, fmtMoney } from '../utils/format'

const state = useUser()
const rows = ref([])
const items = ref([])
const customers = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const sellDialog = ref(false)
const detailDrawer = ref(false)
const detail = ref(null)
const cardRecords = ref([])
const query = reactive({ page: 1, size: 10, status: null, itemId: null, keyword: '' })
const sellForm = reactive({ customerId: null, itemId: null, totalTimes: 10, amount: 0 })

const isManager = computed(() => state.user?.roleCode === 'manager')
const pendingRefund = computed(() => rows.value.filter((r) => r.status === 5).length)

async function load() {
  loading.value = true
  try {
    const res = await cardPage({ ...query })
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
  query.itemId = null
  query.keyword = ''
  reload()
}

async function openSell() {
  sellForm.customerId = null
  sellForm.itemId = null
  sellForm.totalTimes = 10
  sellForm.amount = 0
  sellDialog.value = true
  await searchCustomer('')
}

async function searchCustomer(kw) {
  const res = await request.get('/appointment/customer-options', { params: { keyword: kw } })
  customers.value = res.data || []
}

function recalc() {
  const item = items.value.find((i) => i.id === sellForm.itemId)
  if (item) {
    sellForm.amount = Math.round(Number(item.price) * sellForm.totalTimes * 0.85 * 100) / 100
  }
}

async function doSell() {
  if (!sellForm.customerId || !sellForm.itemId) {
    ElMessage.warning('请选择顾客与项目')
    return
  }
  saving.value = true
  try {
    const res = await cardCreate({ ...sellForm })
    ElMessage.success('售卡成功：' + res.data.cardNo)
    sellDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function openDetail(row) {
  const [d, r] = await Promise.all([cardDetail(row.id), apiCardRecords(row.id)])
  detail.value = d.data
  cardRecords.value = r.data || []
  detailDrawer.value = true
}

async function refund(row) {
  const { value } = await ElMessageBox.prompt(
    `退卡按「剩余 ${row.remainTimes} 次 × 单次价 × 0.8」折算，已用次数不退。请填写退卡原因`,
    '申请退卡', { inputPlaceholder: '如：顾客搬家，无法继续到店' }
  )
  const res = await cardRefund(row.id, { reason: value })
  ElMessage.success(`已提交审批，预计退款 ¥${fmtMoney(res.data.refund)}`)
  load()
}

async function approve(row, pass) {
  await ElMessageBox.confirm(
    pass ? `确认通过退卡？退款金额按剩余 ${row.remainTimes} 次折算。` : '确认驳回该退卡申请？',
    pass ? '审批退卡' : '驳回退卡', { type: 'warning' }
  )
  const res = await cardApprove(row.id, pass)
  ElMessage.success(res.data.message)
  load()
}

async function extend(row) {
  await ElMessageBox.confirm(`确认将该卡延期 30 天？每张卡仅可申请一次。`, '卡延期', { type: 'warning' })
  const res = await cardExtend(row.id, 30)
  ElMessage.success(res.data.message)
  load()
}

onMounted(async () => {
  await load()
  const res = await itemList({})
  items.value = res.data || []
})
</script>

<style scoped>
.kv { width: 100%; border-collapse: collapse; }
.kv td { padding: 8px 0; border-bottom: 1px solid #f0ebdf; font-size: 13px; }
.kv td:first-child { width: 84px; color: var(--ink-2); }
.kv tr:last-child td { border-bottom: 0; }
</style>
