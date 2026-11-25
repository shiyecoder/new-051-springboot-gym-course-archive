<template>
  <div>
    <!-- 首屏：场馆实景 + 数据 -->
    <section class="hero">
      <img class="bg" :src="'/brand/login-bg.jpg'" alt="砺行健身房">
      <div class="mask"></div>
      <div class="inner">
        <div class="kicker">一对一私教 · 4 周复测 · 数据驱动</div>
        <h1>练得对不对<br>体测说了算</h1>
        <p class="sub">每节课记录负荷，每 4 周复测一次体成分与围度。教练按你的数据改计划，续课之前先看成果。</p>
        <div class="cta">
          <router-link to="/portal/packages" class="btn primary">看课包与价格<Icon name="arrow" :size="15" /></router-link>
          <router-link to="/portal/booking" class="btn ghost">直接约一节课</router-link>
        </div>
        <div class="kpis">
          <div><b>{{ stats.memberCount || 0 }}</b><small>在练会员</small></div>
          <div><b>{{ stats.coachCount || 0 }}</b><small>持证私教</small></div>
          <div><b>{{ stats.sessions || 0 }}</b><small>已消课时</small></div>
          <div><b>{{ reviews.length ? avgScore : '5.0' }}</b><small>会员评分</small></div>
        </div>
      </div>
    </section>

    <div class="wrap">
      <!-- 教练 -->
      <div class="sec-h">
        <h2>私教团队</h2><span class="sub">按擅长方向挑选，档期实时可约</span>
        <div class="sp"></div>
        <router-link to="/portal/coaches" class="more">全部教练<Icon name="arrow" :size="13" /></router-link>
      </div>
      <div class="coaches">
        <div v-for="c in coaches.slice(0, 4)" :key="c.id" class="pcard coach" @click="goBook(c)">
          <div class="cimg">
            <img :src="c.avatar" :alt="c.name">
            <span class="badge" v-if="c.freeSlots > 0">{{ c.freeSlots }} 个空档</span>
          </div>
          <div class="b">
            <div class="cn">{{ c.name }} <span class="score"><Icon name="star" :size="12" />{{ c.score }}</span></div>
            <div class="sp-txt">擅长 {{ c.specialty }}</div>
            <div class="cmeta">带 {{ c.memberCount }} 位会员 · {{ c.sessions }} 节课</div>
          </div>
        </div>
      </div>

      <!-- 课包 -->
      <div class="sec-h">
        <h2>课包与价格</h2><span class="sub">按节数计价，有效期内在系统里随时约</span>
        <div class="sp"></div>
        <router-link to="/portal/packages" class="more">全部课包<Icon name="arrow" :size="13" /></router-link>
      </div>
      <div class="packages">
        <div v-for="p in products.slice(0, 3)" :key="p.id" class="pack" @click="$router.push('/portal/packages')">
          <img :src="p.cover" :alt="p.name">
          <div class="pb">
            <b>{{ p.name }}</b>
            <small>{{ p.description }}</small>
            <div class="pr"><em>¥{{ p.price }}</em><span>{{ p.totalSessions }} 节 · 单节 ¥{{ p.unitPrice }}</span></div>
          </div>
        </div>
      </div>

      <!-- 口碑 + 公告 -->
      <div class="cols">
        <div class="card">
          <div class="card-h"><h2>会员怎么说</h2><div class="sp"></div><span class="muted">来自真实课程评价</span></div>
          <div v-for="r in reviews" :key="r.id" class="review">
            <div class="rh">
              <img :src="r.avatar" alt="">
              <div><b>{{ r.memberName }}</b><small>{{ r.goal }} · {{ r.coachName }}</small></div>
              <el-rate :model-value="r.score" disabled size="small" />
            </div>
            <p>{{ r.content }}</p>
          </div>
        </div>
        <div class="card">
          <div class="card-h"><h2>场馆公告</h2><div class="sp"></div>
            <router-link to="/portal/notices" class="more">更多</router-link>
          </div>
          <div v-for="n in notices" :key="n.id" class="notice" @click="openNotice(n)">
            <span class="dt">{{ $fmtDate(n.publishAt || n.createTime) }}</span>
            <span class="tt">{{ n.title }}</span>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="noticeDlg" :title="notice?.title" width="560px">
      <p class="nc">{{ notice?.content }}</p>
      <div class="muted" style="text-align:right">{{ $fmt(notice?.publishAt || notice?.createTime) }}</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import Icon from '@/components/Icon.vue'
import { publicApi } from '@/api'

const router = useRouter()
const stats = ref({})
const coaches = ref([])
const products = ref([])
const reviews = ref([])
const notices = ref([])
const noticeDlg = ref(false)
const notice = ref(null)

const avgScore = computed(() => {
  if (!reviews.value.length) return '5.0'
  return (reviews.value.reduce((s, r) => s + r.score, 0) / reviews.value.length).toFixed(1)
})

function goBook(c) {
  router.push({ path: '/portal/booking', query: { coachId: c.id } })
}

function openNotice(n) {
  notice.value = n
  noticeDlg.value = true
}

onMounted(async () => {
  const d = await publicApi.home()
  stats.value = d.stats || {}
  coaches.value = d.coaches || []
  products.value = d.products || []
  reviews.value = d.reviews || []
  notices.value = d.notices || []
})
</script>

<style scoped>
.hero { position: relative; height: 468px; overflow: hidden; }
.hero .bg { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; }
.hero .mask { position: absolute; inset: 0; background: linear-gradient(90deg, rgba(12, 14, 17, .92) 0%, rgba(12, 14, 17, .74) 46%, rgba(12, 14, 17, .3) 100%); }
.hero .inner { position: relative; max-width: 1180px; margin: 0 auto; padding: 58px 0 0; color: #fff; }
.kicker { font-size: 12px; letter-spacing: 2px; color: #F0B7A9; margin-bottom: 12px; }
.hero h1 { font-size: 44px; line-height: 1.22; font-weight: 600; letter-spacing: 1px; }
.hero .sub { max-width: 520px; margin: 15px 0 24px; font-size: 14px; color: rgba(255, 255, 255, .74); }
.cta { display: flex; gap: 12px; }
.btn { display: inline-flex; align-items: center; gap: 6px; padding: 10px 20px; border-radius: 10px; font-size: 14px; }
.btn.primary { background: var(--brand); color: #fff; }
.btn.primary:hover { background: var(--brand-d); }
.btn.ghost { border: 1px solid rgba(255, 255, 255, .38); color: #fff; }
.btn.ghost:hover { background: rgba(255, 255, 255, .1); }
.kpis { display: flex; gap: 46px; margin-top: 40px; }
.kpis b { font-size: 26px; font-weight: 600; display: block; font-variant-numeric: tabular-nums; }
.kpis small { font-size: 12px; color: rgba(255, 255, 255, .6); }
.coaches { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; }
.coach { background: #fff; }
.cimg { position: relative; }
.cimg img { width: 100%; aspect-ratio: 1/1; object-fit: cover; display: block; }
.badge { position: absolute; left: 10px; bottom: 10px; background: rgba(23, 26, 30, .78); color: #fff; font-size: 11px; padding: 2px 8px; border-radius: 99px; }
.cn { display: flex; align-items: center; justify-content: space-between; font-size: 14.5px; font-weight: 600; }
.score { display: inline-flex; align-items: center; gap: 3px; font-size: 12px; color: var(--warn); font-weight: 500; }
.sp-txt { font-size: 12.5px; color: var(--t2); margin-top: 2px; }
.cmeta { font-size: 11.5px; color: var(--t3); margin-top: 3px; }
.packages { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; }
.pack { background: #fff; border-radius: 14px; overflow: hidden; box-shadow: var(--sh); cursor: pointer; transition: .18s; }
.pack:hover { transform: translateY(-3px); box-shadow: var(--sh2); }
.pack img { width: 100%; aspect-ratio: 16/9; object-fit: cover; display: block; }
.pb { padding: 12px 14px 14px; }
.pb b { font-size: 15px; }
.pb small { display: block; color: var(--t3); font-size: 12px; margin: 3px 0 8px; height: 34px; overflow: hidden; }
.pr { display: flex; align-items: baseline; gap: 8px; }
.pr em { font-style: normal; color: var(--brand); font-size: 19px; font-weight: 600; }
.pr span { font-size: 11.5px; color: var(--t3); }
.cols { display: grid; grid-template-columns: 1.35fr 1fr; gap: 14px; margin-top: 26px; }
.review { padding: 10px 0; border-bottom: 1px dashed var(--line); }
.review:last-child { border-bottom: 0; }
.rh { display: flex; align-items: center; gap: 8px; }
.rh img { width: 30px; height: 30px; border-radius: 50%; object-fit: cover; }
.rh b { font-size: 13px; font-weight: 500; }
.rh small { display: block; color: var(--t3); font-size: 11px; }
.rh .el-rate { margin-left: auto; }
.review p { margin: 6px 0 0; font-size: 13px; color: var(--t2); }
.notice { display: flex; gap: 10px; align-items: baseline; padding: 9px 0; border-bottom: 1px dashed var(--line); cursor: pointer; font-size: 13px; }
.notice:last-child { border-bottom: 0; }
.notice .dt { color: var(--t3); font-size: 11.5px; flex: none; }
.notice .tt { color: var(--t1); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.notice:hover .tt { color: var(--brand); }
.more { display: flex; align-items: center; gap: 2px; font-size: 12.5px; color: var(--t3); }
.nc { white-space: pre-wrap; line-height: 1.8; }
</style>
