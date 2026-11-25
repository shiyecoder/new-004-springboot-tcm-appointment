<template>
  <div>
    <div class="page-head">
      <div>
        <h2>服务记录</h2>
        <p>核销即生成；顾客评价计入技师星级</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
      </div>
    </div>

    <div class="filter-bar">
      <span class="label">技师</span>
      <el-select v-model="query.therapistId" clearable placeholder="全部技师" class="w220">
        <el-option v-for="t in therapists" :key="t.id" :label="t.name" :value="t.id" />
      </el-select>
      <span class="label">评分</span>
      <el-select v-model="query.star" clearable placeholder="全部评分" class="w220">
        <el-option v-for="s in [5, 4, 3, 2, 1]" :key="s" :label="`${s} 星`" :value="s" />
      </el-select>
      <span class="label">日期</span>
      <el-date-picker v-model="query.date" type="date" value-format="YYYY-MM-DD"
                      placeholder="全部日期" clearable style="width: 170px" />
      <el-button type="primary" @click="reload">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="table-box">
      <el-table :data="rows" v-loading="loading" row-key="id">
        <el-table-column label="服务时间" min-width="150">
          <template #default="{ row }">{{ fmtMinute(row.serviceTime) }}</template>
        </el-table-column>
        <el-table-column prop="customerName" label="顾客" min-width="90" />
        <el-table-column prop="therapistName" label="技师" min-width="80" />
        <el-table-column prop="itemName" label="项目" min-width="120" />
        <el-table-column prop="content" label="服务内容" min-width="180" show-overflow-tooltip />
        <el-table-column prop="appointNo" label="来源预约" min-width="150" />
        <el-table-column label="评分" min-width="90">
          <template #default="{ row }">
            <span v-if="row.star" class="tag" :class="row.star >= 4 ? 'tag-gold' : 'tag-gray'">
              {{ row.star }} 星
            </span>
            <span v-else class="muted">未评价</span>
          </template>
        </el-table-column>
        <el-table-column prop="comment" label="评价" min-width="200" show-overflow-tooltip />
        <el-table-column label="操作" width="80" align="right">
          <template #default="{ row }">
            <el-button v-if="!row.star" link type="primary" @click="openComment(row)">评价</el-button>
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

    <el-dialog v-model="dialog" title="评价服务" width="440px">
      <el-form label-width="64px">
        <el-form-item label="评分">
          <el-rate v-model="form.star" :max="5" show-score score-template="{value} 星" />
        </el-form-item>
        <el-form-item label="评价">
          <el-input v-model="form.comment" type="textarea" :rows="3" placeholder="说说本次服务体验" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="doComment">提交评价</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { recordComment, recordPage, therapistOptions } from '../api'
import { fmtMinute } from '../utils/format'

const rows = ref([])
const therapists = ref([])
const total = ref(0)
const loading = ref(false)
const dialog = ref(false)
const form = reactive({ recordId: null, star: 5, comment: '' })
const query = reactive({ page: 1, size: 10, therapistId: null, star: null, date: '' })

async function load() {
  loading.value = true
  try {
    const res = await recordPage({ ...query })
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
  query.therapistId = null
  query.star = null
  query.date = ''
  reload()
}

function openComment(row) {
  form.recordId = row.id
  form.star = 5
  form.comment = ''
  dialog.value = true
}

async function doComment() {
  const res = await recordComment({ ...form })
  ElMessage.success(res.data.message || '评价成功')
  dialog.value = false
  load()
}

onMounted(async () => {
  await load()
  const res = await therapistOptions()
  therapists.value = res.data || []
})
</script>
