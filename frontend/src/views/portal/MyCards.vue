<template>
  <div>
    <div class="page-head">
      <div>
        <h2>我的疗程卡</h2>
        <p>按次扣减，过期不可核销；剩余次数可申请退卡，按剩余次数 × 单次价 × 0.8 折算</p>
      </div>
      <div class="right">
        <el-button @click="router.push('/portal/book')">用卡预约</el-button>
      </div>
    </div>

    <div v-loading="loading">
      <div class="grid g3" v-if="rows.length">
        <div class="course-card" :class="{ gold: c.status !== 1 }" v-for="c in rows" :key="c.id">
          <div class="no">{{ c.cardNo }}</div>
          <h4>{{ c.itemName || '疗程卡' }}</h4>
          <div class="n">{{ c.remainTimes }} <small>/ {{ c.totalTimes }} 次可用</small></div>
          <div class="progress">
            <i :style="{ width: usedPercent(c) + '%' }" />
          </div>
          <div class="meta">
            <span>购卡 {{ fmtDate(c.createTime) }}</span>
            <span>到期 {{ fmtDate(c.expireDate) }}</span>
          </div>
          <div class="meta">
            <span>余额折算 ¥ {{ fmtMoney(c.amount) }}</span>
            <span :class="{ warn: c.expireDays !== null && c.expireDays <= 30 }">
              {{ expireText(c.expireDays) }}
            </span>
          </div>
          <div class="ops">
            <span class="badge">{{ CARD_STATUS[c.status]?.text || '—' }}</span>
            <el-button size="small" text @click="openDetail(c)">消费明细</el-button>
            <el-button v-if="c.status === 1" size="small" text @click="askRefund(c)">申请退卡</el-button>
            <el-button v-if="c.status === 3" size="small" text @click="askExtend(c)">申请延期</el-button>
          </div>
        </div>
      </div>
      <el-empty v-else-if="!loading" description="还没有疗程卡，可在到店时向前台购买">
        <el-button type="primary" @click="router.push('/portal/home')">看看项目</el-button>
      </el-empty>
    </div>

    <div class="card mt18">
      <div class="card-h">
        <h3>购卡须知</h3>
      </div>
      <ul class="rules">
        <li>疗程卡按项目购买，仅可预约对应项目的服务，不可跨项目使用。</li>
        <li>每次到店核销扣减 1 次；开始前 2 小时内取消视为爽约，同样扣减 1 次。</li>
        <li>卡过期后不能核销，可申请延期一次，由馆长审批，默认延长 30 天。</li>
        <li>退卡需馆长审批；已用次数不退，退款 = 剩余次数 × 单次价 × 0.8。</li>
      </ul>
    </div>

    <el-dialog v-model="detailDialog" title="消费明细" width="560px">
      <div class="d-head">
        <span class="tag tag-green">{{ current?.cardNo }}</span>
        <span class="muted">{{ current?.itemName }} · 余 {{ current?.remainTimes }} 次</span>
      </div>
      <el-table :data="detailRows" size="small">
        <el-table-column prop="time" label="服务时间" width="170">
          <template #default="{ row }">{{ fmtTime(row.time) }}</template>
        </el-table-column>
        <el-table-column prop="itemName" label="项目" min-width="110" />
        <el-table-column prop="therapistName" label="技师" min-width="90" />
        <el-table-column prop="change" label="次数变动" width="90" align="right">
          <template #default="{ row }">
            <span style="color: var(--red)">{{ row.change }} 次</span>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!detailRows.length" description="暂无扣次记录" :image-size="70" />
    </el-dialog>

    <el-dialog v-model="refundDialog" title="申请退卡" width="480px">
      <div class="quote">
        <div class="q-line"><span>剩余次数</span><b>{{ quote.remainTimes }} 次</b></div>
        <div class="q-line"><span>单次价格</span><b>¥ {{ fmtMoney(quote.singlePrice) }}</b></div>
        <div class="q-line"><span>折算比例</span><b>× 0.8</b></div>
        <div class="q-line total"><span>预计退款</span><b>¥ {{ fmtMoney(quote.refund) }}</b></div>
        <p class="muted">{{ quote.rule }}</p>
      </div>
      <el-input v-model="refundReason" type="textarea" :rows="2" placeholder="退卡原因（选填）" class="mt14" />
      <template #footer>
        <el-button @click="refundDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doRefund">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { cardDetail, cardMy, cardRecords, cardRefund } from '../../api'
import { CARD_STATUS, expireText, fmtDate, fmtMoney, fmtTime } from '../../utils/format'

const router = useRouter()
const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const detailDialog = ref(false)
const detailRows = ref([])
const current = ref(null)
const refundDialog = ref(false)
const refundReason = ref('')
const quote = reactive({ remainTimes: 0, singlePrice: 0, refund: 0, rule: '' })

function usedPercent(c) {
  const total = c.totalTimes || 1
  return Math.min(100, Math.round(((c.usedTimes || 0) / total) * 100))
}

async function load() {
  loading.value = true
  try {
    const res = await cardMy()
    rows.value = res.data || []
  } finally {
    loading.value = false
  }
}

async function openDetail(c) {
  current.value = c
  detailDialog.value = true
  const res = await cardRecords(c.id)
  detailRows.value = res.data || []
}

async function askRefund(c) {
  current.value = c
  const res = await cardDetail(c.id)
  // 后端只返回卡本身，折算结果需要按同一规则本地预览，提交后以后端为准
  const remain = (res.data.totalTimes || 0) - (res.data.usedTimes || 0)
  const price = Number(res.data.itemPrice || 0)
  quote.remainTimes = Math.max(remain, 0)
  quote.singlePrice = price
  quote.refund = Math.round(quote.remainTimes * price * 0.8 * 100) / 100
  quote.rule = '剩余次数 × 单次价 × 0.8，已用次数不退；提交后由馆长审批'
  refundReason.value = ''
  refundDialog.value = true
}

async function doRefund() {
  saving.value = true
  try {
    const res = await cardRefund(current.value.id, { reason: refundReason.value })
    quote.refund = res.data.refund
    quote.remainTimes = res.data.remainTimes
    quote.rule = res.data.rule
    ElMessage.success('退卡申请已提交，等待馆长审批')
    refundDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

function askExtend(c) {
  ElMessageBox.confirm('卡已过期，可申请延期一次（默认 30 天），需馆长审批。是否提交申请？', '申请延期', { type: 'warning' })
    .then(() => ElMessage.info('已记录，请到前台办理延期审批'))
    .catch(() => {})
}

onMounted(load)
</script>

<style scoped>
.course-card .meta { display: flex; justify-content: space-between; font-size: 11.5px; color: #b9d2c8; margin-top: 8px; position: relative; z-index: 2; }
.course-card .meta .warn { color: #ffd479; }
.course-card .ops { display: flex; align-items: center; gap: 6px; margin-top: 12px; position: relative; z-index: 2; }
.course-card .ops .el-button { color: #d7e8e1; }
.course-card .ops .el-button:hover { color: #fff; }
.badge {
  font-size: 11px; padding: 1px 8px; border-radius: 20px;
  background: rgba(255, 255, 255, .14); color: #eaf4ef;
}
.rules { margin: 0; padding-left: 18px; font-size: 13px; color: var(--ink-2); line-height: 2; }
.d-head { display: flex; align-items: center; gap: 10px; margin-bottom: 12px; }
.quote { background: #f3eee1; border-radius: 10px; padding: 14px 16px; }
.q-line { display: flex; justify-content: space-between; font-size: 13px; padding: 5px 0; }
.q-line.total { border-top: 1px dashed #d8cfb9; margin-top: 6px; padding-top: 9px; }
.q-line.total b { color: var(--red); font-size: 18px; }
</style>
