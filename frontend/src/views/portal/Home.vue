<template>
  <div>
    <section class="hero">
      <div class="flex1">
        <h2>岐黄堂 · 传统理疗馆</h2>
        <p>推拿、针灸、艾灸、拔罐、外治五类项目，资深技师一对一。选好项目与技师，线上挑时段，到店直接核销，不必排队。</p>
        <div class="kpis">
          <div>
            <b>{{ items.length }}</b>
            <span>在售项目</span>
          </div>
          <div>
            <b>{{ therapists.length }}</b>
            <span>在岗技师</span>
          </div>
          <div>
            <b>{{ myCards.length }}</b>
            <span>我的疗程卡</span>
          </div>
        </div>
      </div>
      <div class="hero-act">
        <el-button size="large" type="warning" @click="router.push('/portal/book')">立即预约</el-button>
        <span>营业时间 09:00 - 17:30</span>
      </div>
    </section>

    <div class="sec-head">
      <h3>理疗项目</h3>
      <div class="chips">
        <span class="chip" :class="{ on: !category }" @click="category = ''">全部</span>
        <span v-for="c in categories" :key="c" class="chip" :class="{ on: category === c }"
              @click="category = c">{{ c }}</span>
      </div>
    </div>

    <div class="items" v-loading="loading">
      <div class="item-card" v-for="it in filtered" :key="it.id">
        <img :src="it.coverUrl || it.cover || '/uploads/seed/item/01.jpg'" :alt="it.name" />
        <div class="b">
          <h4>{{ it.name }}</h4>
          <div class="m">
            <span class="tag tag-green">{{ it.category }}</span>
            <span>{{ it.duration }} 分钟</span>
          </div>
          <p class="ind">{{ it.indication || '适用于日常筋骨调理' }}</p>
          <div class="f">
            <div class="price">¥ {{ fmtMoney(it.price) }} <small>/ 次</small></div>
            <el-button size="small" type="primary" style="margin-left: auto"
                       @click="goBook(it)">预约该项目</el-button>
          </div>
        </div>
      </div>
      <el-empty v-if="!loading && !filtered.length" description="该项目分类暂未开放" />
    </div>

    <div class="sec-head mt18">
      <h3>技师团队</h3>
      <span class="muted">按擅长项目匹配，星级来自顾客评价</span>
    </div>
    <div class="grid g3">
      <div class="card tp" v-for="t in therapists" :key="t.id">
        <img :src="t.avatar || '/uploads/seed/therapist/01.jpg'" :alt="t.name" />
        <div class="flex1">
          <h4>{{ t.name }}</h4>
          <div class="star">★ {{ t.star ?? '5.0' }}</div>
          <p class="muted">{{ t.intro || '从业多年，手法稳' }}</p>
        </div>
      </div>
      <el-empty v-if="!therapists.length" description="暂未配置技师" style="grid-column: span 3" />
    </div>

    <div class="card mt18">
      <div class="card-h">
        <h3>公告</h3>
        <span class="sub">来自馆内通知</span>
      </div>
      <ul class="notices">
        <li v-for="n in notices" :key="n.id">
          <span class="tag tag-gold">{{ fmtDate(n.createTime) }}</span>
          <b>{{ n.title }}</b>
          <span class="muted">{{ n.content }}</span>
        </li>
        <li v-if="!notices.length" class="muted">暂无公告</li>
      </ul>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { cardMy, itemList, noticeList, therapistAvailable } from '../../api'
import { fmtDate, fmtMoney } from '../../utils/format'

const router = useRouter()
const items = ref([])
const therapists = ref([])
const myCards = ref([])
const notices = ref([])
const loading = ref(false)
const category = ref('')

const categories = ['推拿', '针灸', '艾灸', '拔罐', '外治']

const filtered = computed(() => category.value ? items.value.filter(i => i.category === category.value) : items.value)

function goBook(it) {
  router.push({ path: '/portal/book', query: { itemId: it.id } })
}

async function load() {
  loading.value = true
  try {
    const [a, b, c, d] = await Promise.all([
      itemList({ status: 1 }),
      therapistAvailable(),
      cardMy({ status: 1 }),
      noticeList()
    ])
    items.value = a.data || []
    therapists.value = b.data || []
    myCards.value = c.data || []
    notices.value = (d.data || []).slice(0, 3)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.hero-act { display: flex; flex-direction: column; align-items: flex-end; gap: 10px; z-index: 2; }
.hero-act span { font-size: 11.5px; color: #a9c6bc; }
.sec-head { display: flex; align-items: center; gap: 14px; margin: 24px 0 14px; }
.sec-head h3 { font-family: var(--serif); font-size: 17px; margin: 0; font-weight: 600; }
.ind { font-size: 12px; color: var(--ink-2); margin: 0 0 10px; height: 32px; overflow: hidden; }
.tp { display: flex; gap: 12px; align-items: center; }
.tp img { width: 56px; height: 56px; border-radius: 50%; object-fit: cover; background: var(--green-100); }
.tp h4 { margin: 0; font-size: 14.5px; }
.tp p { margin: 4px 0 0; }
.star { font-size: 12px; color: var(--gold-600); }
.notices { list-style: none; margin: 0; padding: 0; }
.notices li { display: flex; gap: 10px; align-items: baseline; padding: 9px 0; border-bottom: 1px dashed var(--line); font-size: 13px; }
.notices li:last-child { border-bottom: 0; }
.notices b { font-weight: 600; white-space: nowrap; }
</style>
