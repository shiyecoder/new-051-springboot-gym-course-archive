<template>
  <div class="wrap">
    <div class="sec-h"><h2>私教团队</h2><span class="sub">每位教练都有明确的擅长方向，点开可看评价与空档</span></div>
    <div class="grid">
      <div v-for="c in list" :key="c.id" class="pcard coach" @click="open(c)">
        <div class="cimg">
          <img :src="c.avatar" :alt="c.name">
          <span class="badge" v-if="c.freeSlots > 0">{{ c.freeSlots }} 个空档</span>
          <span class="badge off" v-else>本周已满</span>
        </div>
        <div class="b">
          <div class="cn">{{ c.name }}<span class="score"><Icon name="star" :size="12" />{{ c.score }}</span></div>
          <div class="sp-txt">擅长 {{ c.specialty }}</div>
          <div class="cmeta">带 {{ c.memberCount }} 位会员 · 已完成 {{ c.sessions }} 节课</div>
          <div class="acts">
            <el-button size="small" type="primary" plain @click.stop="goBook(c)">约课</el-button>
            <el-button size="small" @click.stop="open(c)">看评价</el-button>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="dlg" :title="current?.name" width="620px">
      <div v-if="current" class="cd">
        <div class="ch">
          <img :src="current.avatar" alt="">
          <div>
            <h3>{{ current.name }} <span class="chip">{{ current.specialty }}</span></h3>
            <div class="muted">带 {{ current.memberCount }} 位会员 · 已完成 {{ current.sessions }} 节课 · 评分 {{ current.score }}</div>
            <div class="muted">未来 8 天可约时段：{{ current.freeSlots }} 个</div>
          </div>
        </div>
        <h4>会员评价</h4>
        <div v-for="r in coachReviews" :key="r.id" class="rv">
          <div class="rh">
            <img :src="r.avatar" alt="">
            <b>{{ r.memberName }}</b>
            <el-rate :model-value="r.score" disabled size="small" />
            <span class="muted">{{ $fmtDate(r.createTime) }}</span>
          </div>
          <p>{{ r.content }}</p>
        </div>
        <div v-if="!coachReviews.length" class="empty">还没有评价</div>
      </div>
      <template #footer>
        <el-button @click="dlg = false">关闭</el-button>
        <el-button type="primary" @click="goBook(current)">去约这位教练</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import Icon from '@/components/Icon.vue'
import { publicApi } from '@/api'

const router = useRouter()
const list = ref([])
const dlg = ref(false)
const current = ref(null)
const coachReviews = ref([])

async function open(c) {
  current.value = c
  coachReviews.value = await publicApi.reviews(c.id, 8)
  dlg.value = true
}

function goBook(c) {
  router.push({ path: '/portal/booking', query: { coachId: c.id } })
}

onMounted(async () => {
  list.value = await publicApi.coaches()
})
</script>

<style scoped>
.grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; }
.cimg { position: relative; }
.cimg img { width: 100%; aspect-ratio: 1/1; object-fit: cover; display: block; }
.badge { position: absolute; left: 10px; bottom: 10px; background: rgba(23, 26, 30, .78); color: #fff; font-size: 11px; padding: 2px 8px; border-radius: 99px; }
.badge.off { background: rgba(200, 69, 47, .88); }
.cn { display: flex; align-items: center; justify-content: space-between; font-size: 15px; font-weight: 600; }
.score { display: inline-flex; align-items: center; gap: 3px; font-size: 12px; color: var(--warn); font-weight: 500; }
.sp-txt { font-size: 12.5px; color: var(--t2); margin-top: 2px; }
.cmeta { font-size: 11.5px; color: var(--t3); margin: 3px 0 9px; }
.acts { display: flex; gap: 6px; }
.cd .ch { display: flex; gap: 14px; align-items: center; margin-bottom: 14px; }
.cd .ch img { width: 72px; height: 72px; border-radius: 50%; object-fit: cover; }
.cd h3 { font-size: 18px; display: flex; align-items: center; gap: 8px; }
.cd h4 { margin: 14px 0 8px; font-size: 14px; }
.rv { padding: 8px 0; border-bottom: 1px dashed var(--line); }
.rv:last-child { border-bottom: 0; }
.rh { display: flex; align-items: center; gap: 8px; font-size: 12.5px; }
.rh img { width: 26px; height: 26px; border-radius: 50%; object-fit: cover; }
.rv p { margin: 6px 0 0; font-size: 13px; color: var(--t2); }
</style>
