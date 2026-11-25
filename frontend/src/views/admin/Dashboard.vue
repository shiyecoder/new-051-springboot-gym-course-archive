<template>
  <div class="dash">
    <div class="kpi-row">
      <div class="stat"><div class="k">在练会员</div><div class="v">{{ k.memberCount }}</div><div class="d">本月新增 {{ k.monthNewMembers }} 人</div></div>
      <div class="stat g"><div class="k">有效课包</div><div class="v">{{ k.activePackages }}</div><div class="d">{{ k.expiring }} 个 15 天内到期</div></div>
      <div class="stat b"><div class="k">今日课程</div><div class="v">{{ k.todayClasses }}</div><div class="d">{{ k.todayPending }} 节待消课</div></div>
      <div class="stat o"><div class="k">本月营收</div><div class="v">{{ shortMoney(k.monthRevenue) }}</div><div class="d">课包销售合计</div></div>
      <div class="stat p"><div class="k">今日到店</div><div class="v">{{ k.todayClasses - k.todayPending }}</div><div class="d">已完成课时</div></div>
      <div class="stat"><div class="k">待续课</div><div class="v">{{ k.expiring }}</div><div class="d">剩余 ≤3 节或临近到期</div></div>
    </div>

    <div class="grid">
      <div class="card c1">
        <div class="card-h"><h2>近 6 个月营收与新增会员</h2><span class="muted">单位：元 / 人</span></div>
        <EChart :option="revenueOption" />
      </div>
      <div class="card c2">
        <div class="card-h"><h2>会员目标分布</h2></div>
        <EChart :option="goalOption" />
      </div>

      <div class="card c3">
        <div class="card-h"><h2>教练课时排行</h2><span class="muted">已完成</span></div>
        <EChart :option="rankOption" />
      </div>
      <div class="card c4">
        <div class="card-h"><h2>到店分布</h2><span class="muted">周一至周日</span></div>
        <EChart :option="weekOption" />
      </div>
      <div class="card c5">
        <div class="card-h"><h2>约课状态</h2></div>
        <EChart :option="statusOption" />
      </div>

      <div class="card c6">
        <div class="card-h">
          <h2>今日课程表</h2>
          <div class="sp"></div>
          <span class="muted">{{ today2 }}</span>
        </div>
        <div class="today">
          <div v-for="t in d.todayList" :key="t.id" class="row">
            <span class="tm num">{{ t.time }}</span>
            <img class="av" :src="avatarOf(t.memberName)" alt="">
            <span class="nm">{{ t.memberName }}</span>
            <span class="co">{{ t.coachName }}</span>
            <span class="chip" :class="{ o: t.status === 0, s: t.status === 1 }">{{ statusText(t.status) }}</span>
          </div>
          <div v-if="!d.todayList || !d.todayList.length" class="empty">今天没有排课</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import EChart from '@/components/EChart.vue'
import { statApi } from '@/api'

const d = ref({ kpi: {}, months: [], revenueTrend: [], newMemberTrend: [], goalDist: [], coachRank: [], weekDist: [], bookingStatus: [], productSales: [], todayList: [] })
const k = computed(() => d.value.kpi || {})
const today2 = computed(() => new Date().toISOString().slice(0, 10))

const AXIS = { color: '#93999F', fontSize: 11 }
const SPLIT = { lineStyle: { color: '#F0EBE4' } }

const revenueOption = computed(() => ({
  grid: { left: 46, right: 40, top: 26, bottom: 24 },
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: d.value.months, axisLabel: AXIS, axisLine: { lineStyle: { color: '#E5E0D9' } }, axisTick: { show: false } },
  yAxis: [
    { type: 'value', axisLabel: AXIS, splitLine: SPLIT, name: '营收', nameTextStyle: AXIS },
    { type: 'value', axisLabel: AXIS, splitLine: { show: false }, name: '新增', nameTextStyle: AXIS }
  ],
  series: [
    { name: '营收', type: 'bar', barWidth: 22, itemStyle: { color: '#C8452F', borderRadius: [5, 5, 0, 0] }, data: d.value.revenueTrend },
    { name: '新增会员', type: 'line', yAxisIndex: 1, smooth: true, symbolSize: 6, itemStyle: { color: '#2B3138' }, lineStyle: { width: 2 }, data: d.value.newMemberTrend }
  ]
}))

const goalOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, textStyle: AXIS, itemWidth: 8, itemHeight: 8 },
  series: [{
    type: 'pie', radius: ['40%', '64%'], center: ['50%', '44%'],
    itemStyle: { borderColor: '#fff', borderWidth: 2 },
    label: { show: false },
    color: ['#C8452F', '#2B3138', '#E0A24A', '#8C6A4F', '#7C8C7A', '#B9B1A7'],
    data: d.value.goalDist
  }]
}))

const rankOption = computed(() => ({
  grid: { left: 62, right: 26, top: 10, bottom: 8 },
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  xAxis: { type: 'value', axisLabel: AXIS, splitLine: SPLIT },
  yAxis: { type: 'category', data: (d.value.coachRank || []).map(x => x.name).reverse(), axisLabel: AXIS, axisTick: { show: false }, axisLine: { show: false } },
  series: [{
    type: 'bar', barWidth: 13,
    itemStyle: { color: '#C8452F', borderRadius: [0, 4, 4, 0] },
    label: { show: true, position: 'right', fontSize: 11, color: '#5B6169' },
    data: (d.value.coachRank || []).map(x => x.value).reverse()
  }]
}))

const weekOption = computed(() => ({
  grid: { left: 34, right: 12, top: 16, bottom: 22 },
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: (d.value.weekDist || []).map(x => x.name), axisLabel: AXIS, axisTick: { show: false }, axisLine: { lineStyle: { color: '#E5E0D9' } } },
  yAxis: { type: 'value', axisLabel: AXIS, splitLine: SPLIT },
  series: [{ type: 'bar', barWidth: 14, itemStyle: { color: '#2B3138', borderRadius: [4, 4, 0, 0] }, data: (d.value.weekDist || []).map(x => x.value) }]
}))

const statusOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, textStyle: AXIS, itemWidth: 8, itemHeight: 8 },
  series: [{
    type: 'pie', radius: ['46%', '68%'], center: ['50%', '42%'],
    avoidLabelOverlap: true,
    label: { show: true, fontSize: 11, formatter: '{b} {c}' },
    labelLine: { length: 6, length2: 5 },
    labelLayout: { hideOverlap: true },
    color: ['#E0A24A', '#3F7A56', '#B9B1A7', '#C8452F'],
    data: d.value.bookingStatus
  }]
}))

function shortMoney(v) {
  const n = Number(v || 0)
  return n >= 10000 ? (n / 10000).toFixed(1) + ' 万' : n.toFixed(0)
}
function statusText(s) {
  return { 0: '待上', 1: '已完成', 2: '已取消', 3: '爽约' }[s] || '-'
}
function avatarOf(name) {
  const idx = (String(name).charCodeAt(0) % 8) + 1
  return `/uploads/seed/avatar/0${idx}.jpg`
}

onMounted(async () => {
  d.value = await statApi.dashboard()
})
</script>

<style scoped>
.dash { display: flex; flex-direction: column; gap: 11px; height: calc(100vh - 90px); }
.grid {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 1.35fr 1fr 1fr;
  grid-template-rows: minmax(0, 1.08fr) minmax(0, 1fr);
  gap: 11px;
}
.card { padding: 12px 14px; display: flex; flex-direction: column; min-height: 0; }
.card-h { margin-bottom: 6px; }
.card-h h2 { font-size: 14px; }
.card-h .muted { font-size: 11.5px; }
.c1 { grid-column: 1; grid-row: 1; }
.c2 { grid-column: 2; grid-row: 1; }
.c5 { grid-column: 3; grid-row: 1; }
.c3 { grid-column: 1; grid-row: 2; }
.c4 { grid-column: 2; grid-row: 2; }
.c6 { grid-column: 3; grid-row: 2; }
.c1 :deep(.echart), .c2 :deep(.echart), .c3 :deep(.echart), .c4 :deep(.echart), .c5 :deep(.echart) { flex: 1; min-height: 0; }
.today { flex: 1; min-height: 0; overflow: auto; }
.today .row { display: flex; align-items: center; gap: 7px; padding: 5px 0; border-bottom: 1px dashed #F0EBE4; font-size: 12.5px; }
.today .row:last-child { border-bottom: 0; }
.tm { width: 40px; color: var(--brand); font-weight: 600; }
.av { width: 22px; height: 22px; border-radius: 50%; object-fit: cover; }
.nm { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.co { color: var(--t3); font-size: 11.5px; }
.today .chip { font-size: 11px; padding: 0 7px; }
</style>
