<template>
  <div>
    <div class="page-head">
      <div>
        <h2>服务记录</h2>
        <p>每次到店核销后由技师填写服务内容；未评价的记录可补评，评分计入技师星级</p>
      </div>
    </div>

    <div v-loading="loading">
      <div class="rec" v-for="r in rows" :key="r.id">
        <div class="head">
          <div class="when">{{ fmtTime(r.serviceTime) }}</div>
          <div class="tag tag-gray">{{ r.appointNo || '服务记录' }}</div>
          <div class="flex1" />
          <el-rate v-if="r.star" :model-value="r.star" disabled size="small" />
          <span v-else class="tag tag-gold">待评价</span>
        </div>
        <div class="body">
          <div class="col">
            <span class="k">项目</span>
            <span class="v">{{ r.itemName || '—' }}</span>
          </div>
          <div class="col">
            <span class="k">技师</span>
            <span class="v">{{ r.therapistName || '—' }}</span>
          </div>
          <div class="col wide">
            <span class="k">服务内容</span>
            <span class="v">{{ r.content || '技师未填写明细' }}</span>
          </div>
        </div>
        <div class="comment" v-if="r.comment">
          <span class="tag tag-green">我的评价</span>
          {{ r.comment }}
          <span class="muted" style="margin-left: 8px">{{ r.commentTime || '' }}</span>
        </div>
        <div class="ops" v-if="!r.star">
          <el-button size="small" type="primary" plain @click="openComment(r)">评价这次服务</el-button>
        </div>
      </div>
      <el-empty v-if="!loading && !rows.length" description="暂无服务记录，完成一次到店服务后会出现在这里">
        <el-button type="primary" @click="router.push('/portal/book')">去预约</el-button>
      </el-empty>
    </div>

    <el-dialog v-model="dialog" title="评价服务" width="460px">
      <div class="c-head">
        <span class="tag tag-green">{{ current?.itemName }}</span>
        <span class="muted">{{ fmtTime(current?.serviceTime) }} · {{ current?.therapistName }}</span>
      </div>
      <el-form label-width="72px">
        <el-form-item label="评分">
          <el-rate v-model="form.star" show-text :texts="['很差', '一般', '还行', '满意', '非常满意']" />
        </el-form-item>
        <el-form-item label="评价">
          <el-input v-model="form.comment" type="textarea" :rows="3" maxlength="120" show-word-limit
                    placeholder="说说手法、环境或服务感受" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">提交评价</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { recordComment, recordMy } from '../../api'
import { fmtTime } from '../../utils/format'

const router = useRouter()
const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const current = ref(null)
const form = reactive({ star: 5, comment: '' })

async function load() {
  loading.value = true
  try {
    const res = await recordMy()
    rows.value = res.data || []
  } finally {
    loading.value = false
  }
}

function openComment(r) {
  current.value = r
  form.star = 5
  form.comment = ''
  dialog.value = true
}

async function submit() {
  saving.value = true
  try {
    await recordComment({ recordId: current.value.id, star: form.star, comment: form.comment })
    ElMessage.success('评价已提交，感谢反馈')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.rec {
  background: var(--paper-2); border: 1px solid var(--line); border-radius: var(--radius);
  padding: 14px 18px; margin-bottom: 12px;
}
.rec .head { display: flex; align-items: center; gap: 10px; padding-bottom: 10px; border-bottom: 1px dashed var(--line); }
.rec .when { font-size: 13px; font-weight: 600; }
.rec .body { display: flex; gap: 26px; padding: 12px 0; }
.rec .col { display: flex; flex-direction: column; gap: 3px; }
.rec .col.wide { flex: 1; }
.rec .k { font-size: 11.5px; color: var(--ink-3); }
.rec .v { font-size: 13px; }
.rec .comment { background: #f3eee1; border-radius: 8px; padding: 9px 12px; font-size: 12.5px; color: var(--ink-2); }
.rec .ops { display: flex; justify-content: flex-end; margin-top: 8px; }
.c-head { display: flex; align-items: center; gap: 10px; margin-bottom: 14px; }
</style>
