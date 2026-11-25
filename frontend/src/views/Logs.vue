<template>
  <div>
    <div class="page-head">
      <div>
        <h2>操作日志</h2>
        <p>由 AOP 切面自动记录写操作：谁、在哪个模块、做了什么、耗时多少</p>
      </div>
    </div>

    <div class="filter-bar">
      <span class="label">模块</span>
      <el-select v-model="query.module" clearable placeholder="全部模块" class="w220">
        <el-option v-for="m in modules" :key="m" :label="m" :value="m" />
      </el-select>
      <span class="label">日期</span>
      <el-date-picker v-model="query.date" type="date" value-format="YYYY-MM-DD"
                      placeholder="选择日期" class="w220" />
      <el-input v-model="query.keyword" placeholder="操作人 / 动作 / 接口" class="w220" clearable
                @keyup.enter="reload" />
      <el-button type="primary" @click="reload">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="table-box">
      <el-table :data="rows" v-loading="loading" row-key="id">
        <el-table-column prop="createTime" label="时间" width="170">
          <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" min-width="110">
          <template #default="{ row }">{{ row.operatorName || ('用户#' + row.operatorId) }}</template>
        </el-table-column>
        <el-table-column prop="module" label="模块" min-width="110">
          <template #default="{ row }">
            <span class="tag tag-gray">{{ row.module }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="action" label="动作" min-width="130" />
        <el-table-column label="请求" min-width="230">
          <template #default="{ row }">
            <span class="mono">{{ row.requestMethod }}</span>
            <span class="uri">{{ row.requestUri }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="ip" label="IP" min-width="120">
          <template #default="{ row }">{{ row.ip || '—' }}</template>
        </el-table-column>
        <el-table-column label="耗时" width="90" align="right">
          <template #default="{ row }">
            <span :class="{ slow: row.costMs > 500 }">{{ row.costMs }} ms</span>
          </template>
        </el-table-column>
        <el-table-column label="参数" width="80" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="showParams(row)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                       v-model:current-page="query.page" v-model:page-size="query.size"
                       :page-sizes="[10, 20, 50]" @change="load" />
      </div>
    </div>

    <el-dialog v-model="paramDialog" title="请求参数" width="560px">
      <pre class="params">{{ paramText }}</pre>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { logPage } from '../api'
import { fmtTime } from '../utils/format'

const modules = ['用户管理', '角色权限', '菜单管理', '理疗项目', '技师档案', '排班维护', '预约管理', '疗程卡', '服务记录', '公告管理', '认证']
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const paramDialog = ref(false)
const paramText = ref('')
const query = reactive({ page: 1, size: 10, module: '', date: null, keyword: '' })

async function load() {
  loading.value = true
  try {
    const res = await logPage(query)
    rows.value = res.data.records || []
    total.value = res.data.total || 0
  } finally {
    loading.value = false
  }
}

function reload() {
  query.page = 1
  load()
}

function reset() {
  query.module = ''
  query.date = null
  query.keyword = ''
  reload()
}

function showParams(row) {
  const raw = row.params
  if (!raw) {
    paramText.value = '（无参数）'
  } else {
    try {
      paramText.value = JSON.stringify(JSON.parse(raw), null, 2)
    } catch (e) {
      paramText.value = raw
    }
  }
  paramDialog.value = true
}

onMounted(load)
</script>

<style scoped>
.mono { font-family: ui-monospace, Menlo, Consolas, monospace; font-size: 11.5px; color: var(--green-700); margin-right: 6px; }
.uri { font-size: 12px; color: var(--ink-2); }
.slow { color: var(--red); }
.params {
  margin: 0; max-height: 420px; overflow: auto; background: #f3eee1; border-radius: 8px;
  padding: 12px; font-size: 12px; line-height: 1.6; white-space: pre-wrap; word-break: break-all;
}
</style>
