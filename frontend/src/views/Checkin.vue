<template>
  <div>
    <div class="page-head">
      <div>
        <h2>到店核销</h2>
        <p>扫描或输入预约号，扣减疗程卡次数并生成服务记录；同一预约只能核销一次</p>
      </div>
    </div>

    <div class="grid g2">
      <div class="card self-start">
        <div class="card-h"><h3>扫码核销</h3><span class="sub">支持扫码枪与手输</span></div>
        <div style="display:flex;gap:10px">
          <el-input v-model="appointNo" size="large" placeholder="请扫描预约二维码或输入预约号"
                    clearable @keyup.enter="preview" />
          <el-button type="primary" size="large" :loading="loading" @click="preview">核销</el-button>
        </div>
        <div class="muted mt8">输入后先展示卡余额与本次扣次，确认后才扣减。</div>

        <div v-if="!info" class="tip-box">
          <div class="tip-row"><b>1</b> 用扫码枪扫顾客手机上的预约二维码，或手工输入以 AP 开头的预约号</div>
          <div class="tip-row"><b>2</b> 核对顾客、项目、技师与预约时段，确认是否使用疗程卡</div>
          <div class="tip-row"><b>3</b> 填写本次服务内容后点「确认核销」，扣 1 次并生成服务记录</div>
          <div class="tip-warn">已完成的预约再次核销会被拦截；过期卡需先办理延期。</div>
        </div>

        <template v-if="info">
          <el-divider />
          <table class="kv">
            <tbody>
              <tr><td>预约号</td><td>{{ info.appointment?.appointNo }}</td></tr>
              <tr><td>顾客</td><td>{{ info.appointment?.customerName }} · {{ info.appointment?.customerPhone }}</td></tr>
              <tr><td>项目 / 技师</td><td>{{ info.appointment?.itemName }} · {{ info.appointment?.therapistName }}</td></tr>
              <tr><td>预约时间</td><td>{{ fmtDate(info.appointment?.appointDate) }} {{ info.appointment?.slotText }}</td></tr>
              <tr v-if="info.card">
                <td>疗程卡</td><td>{{ info.card.cardNo }}（{{ info.card.totalTimes }} 次卡）</td>
              </tr>
              <tr v-if="info.card">
                <td>卡内余额</td>
                <td>
                  <b style="color:var(--green-700);font-size:15px">{{ info.remainTimes }} 次</b>
                  → 本次扣 1 次后剩 <b>{{ Math.max(info.remainTimes - 1, 0) }} 次</b>
                </td>
              </tr>
              <tr v-if="info.card"><td>到期日</td><td>{{ info.card.expireDate }}</td></tr>
              <tr><td>可核销</td>
                <td>
                  <span class="tag" :class="info.canCheckin ? 'tag-green' : 'tag-red'">{{ info.message }}</span>
                </td>
              </tr>
            </tbody>
          </table>

          <div class="mt14">
            <el-input v-model="content" type="textarea" :rows="2"
                      placeholder="服务内容与手法记录（可不填），如：重点松解斜方肌" />
          </div>
          <div class="mt14" style="display:flex;gap:10px">
            <el-button type="primary" :disabled="!info.canCheckin" :loading="doing" @click="doCheckin">
              确认核销并扣次
            </el-button>
            <el-button @click="reset">清空</el-button>
          </div>
        </template>
      </div>

      <div>
        <div class="card">
          <div class="card-h">
            <h3>今日待核销</h3>
            <span class="tag tag-gold">{{ pending.length }} 单</span>
            <div class="right"><el-button link type="primary" @click="loadPending">刷新</el-button></div>
          </div>
          <el-table :data="pending" size="small" v-loading="loadingPending">
            <el-table-column prop="slotText" label="时段" width="92" />
            <el-table-column prop="customerName" label="顾客" min-width="80" />
            <el-table-column prop="itemName" label="项目" min-width="110" show-overflow-tooltip />
            <el-table-column label="操作" width="80" align="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="pick(row)">核销</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div v-if="!pending.length && !loadingPending" class="muted mt8">今天没有待核销的预约</div>
        </div>

        <div class="card mt14">
          <div class="card-h"><h3>今日核销流水</h3></div>
          <el-table :data="done" size="small">
            <el-table-column prop="serviceTime" label="时间" width="150">
              <template #default="{ row }">{{ fmtMinute(row.serviceTime) }}</template>
            </el-table-column>
            <el-table-column prop="customerName" label="顾客" min-width="80" />
            <el-table-column prop="itemName" label="项目" min-width="110" show-overflow-tooltip />
            <el-table-column label="扣次" width="60" align="right">
              <template #default="{ row }">{{ row.cardId ? '1 次' : '单次' }}</template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { appointPage, checkinDo, checkinPreview, recordPage } from '../api'
import { fmtDate, fmtMinute } from '../utils/format'

const route = useRoute()
const appointNo = ref(route.query.no || '')
const content = ref('')
const info = ref(null)
const loading = ref(false)
const doing = ref(false)
const pending = ref([])
const done = ref([])
const loadingPending = ref(false)

function todayStr() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

async function preview() {
  if (!appointNo.value) {
    ElMessage.warning('请输入预约号')
    return
  }
  loading.value = true
  try {
    const res = await checkinPreview(appointNo.value.trim())
    info.value = res.data
  } catch (e) {
    info.value = null
  } finally {
    loading.value = false
  }
}

async function doCheckin() {
  doing.value = true
  try {
    const res = await checkinDo({ appointNo: appointNo.value.trim(), content: content.value })
    ElMessage.success(res.data.message)
    reset()
    loadPending()
    loadDone()
  } finally {
    doing.value = false
  }
}

function reset() {
  appointNo.value = ''
  content.value = ''
  info.value = null
}

function pick(row) {
  appointNo.value = row.appointNo
  preview()
}

async function loadPending() {
  loadingPending.value = true
  try {
    const res = await appointPage({ page: 1, size: 20, status: 0, date: todayStr() })
    pending.value = res.data.records || []
  } finally {
    loadingPending.value = false
  }
}

async function loadDone() {
  const res = await recordPage({ page: 1, size: 10, date: todayStr() })
  done.value = res.data.records || []
}

onMounted(async () => {
  await loadPending()
  await loadDone()
  if (appointNo.value) preview()
})
</script>

<style scoped>
.self-start { align-self: flex-start; }
.tip-box { margin-top: 16px; padding: 14px 16px; background: #f3eee1; border-radius: 10px; }
.tip-row { display: flex; gap: 9px; font-size: 12.5px; color: var(--ink-2); line-height: 1.8; }
.tip-row b {
  flex: 0 0 18px; height: 18px; border-radius: 50%; background: var(--green-700); color: #fff;
  font-size: 11px; display: grid; place-items: center; margin-top: 3px; font-weight: 500;
}
.tip-warn { margin-top: 8px; font-size: 12px; color: var(--gold-600); }
.kv { width: 100%; border-collapse: collapse; }
.kv td { padding: 9px 0; border-bottom: 1px solid #f0ebdf; font-size: 13px; vertical-align: top; }
.kv td:first-child { width: 92px; color: var(--ink-2); }
.kv tr:last-child td { border-bottom: 0; }
</style>
