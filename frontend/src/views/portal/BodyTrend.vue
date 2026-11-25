<template>
  <div class="wrap">
    <div class="sec-h"><h2>体测档案</h2><span class="sub">每 4 周复测，折线往下走就是进步</span></div>

    <div v-if="trend" class="top">
      <div class="card me">
        <img :src="trend.member.avatar" alt="">
        <div>
          <b>{{ trend.member.name }}</b>
          <div class="muted">目标 {{ trend.member.goal }} · 身高 {{ trend.member.height }}cm · 入会 {{ $fmtDate(trend.member.joinDate) }}</div>
        </div>
      </div>
      <div class="stat" v-if="latest">
        <div class="k">最新体重</div><div class="v">{{ latest.weight }}<small> kg</small></div>
        <div class="d" :class="deltaClass('weight')">{{ deltaText('weight') }}</div>
      </div>
      <div class="stat o" v-if="latest">
        <div class="k">体脂率</div><div class="v">{{ latest.bodyFat }}<small> %</small></div>
        <div class="d" :class="deltaClass('bodyFat')">{{ deltaText('bodyFat') }}</div>
      </div>
      <div class="stat b" v-if="latest">
        <div class="k">肌肉量</div><div class="v">{{ latest.muscle }}<small> kg</small></div>
        <div class="d" :class="deltaClass('muscle', true)">{{ deltaText('muscle') }}</div>
      </div>
      <div class="stat p" v-if="latest">
        <div class="k">腰围</div><div class="v">{{ latest.waist }}<small> cm</small></div>
        <div class="d" :class="deltaClass('waist')">{{ deltaText('waist') }}</div>
      </div>
    </div>

    <div class="card chart" v-if="trend">
      <div class="card-h">
        <h2>历次体测对比</h2>
        <div class="sp"></div>
        <span class="eval" :class="levelClass">{{ trend.evaluation?.text }}</span>
      </div>
      <EChart :option="option" style="height:330px" />
    </div>

    <div class="card" v-if="trend">
      <div class="card-h"><h2>体测明细</h2><div class="sp"></div><span class="muted">共 {{ trend.points.length }} 次</span></div>
      <el-table :data="[...trend.points].reverse()" size="default" stripe>
        <el-table-column label="体测日期" width="130"><template #default="{ row }">{{ $fmtDate(row.testDate) }}</template></el-table-column>
        <el-table-column prop="weight" label="体重 kg" width="110" />
        <el-table-column prop="bodyFat" label="体脂率 %" width="110" />
        <el-table-column prop="muscle" label="肌肉量 kg" width="120" />
        <el-table-column prop="waist" label="腰围 cm" width="110" />
        <el-table-column prop="hip" label="臀围 cm" width="110" />
        <el-table-column prop="squatScore" label="深蹲评估" width="110" />
      </el-table>
    </div>

    <div v-if="trend && !trend.points.length" class="card empty">还没有体测记录，第一次到店教练会为你建基线</div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import EChart from '@/components/EChart.vue'
import { bodyTestApi, memberApi } from '@/api'

const trend = ref(null)
const latest = computed(() => trend.value?.points?.[trend.value.points.length - 1] || null)
const delta = computed(() => trend.value?.delta || {})
const levelClass = computed(() => ({
  achieve: 'ok', close: 'warn', miss: 'bad'
}[trend.value?.evaluation?.level] || ''))

function deltaText(k) {
  const v = Number(delta.value[k] || 0)
  if (!v) return '与首次持平'
  const map = { weight: 'kg', bodyFat: '%', muscle: 'kg', waist: 'cm' }
  return `${v > 0 ? '+' : ''}${v}${map[k] || ''} 较首次`
}
function deltaClass(k, upIsGood = false) {
  const v = Number(delta.value[k] || 0)
  if (!v) return 'muted'
  const good = upIsGood ? v > 0 : v < 0
  return good ? 'good' : 'bad'
}

const option = computed(() => {
  const pts = trend.value?.points || []
  return {
    grid: { left: 46, right: 50, top: 34, bottom: 26 },
    tooltip: { trigger: 'axis' },
    legend: { top: 0, textStyle: { fontSize: 11 } },
    xAxis: {
      type: 'category', data: pts.map(p => String(p.testDate).slice(5)),
      axisLabel: { fontSize: 11 }, axisTick: { show: false },
      axisLine: { lineStyle: { color: '#E5E0D9' } }
    },
    yAxis: [
      { type: 'value', name: 'kg / %', nameTextStyle: { fontSize: 11 }, axisLabel: { fontSize: 11 }, splitLine: { lineStyle: { color: '#F0EBE4' } } },
      { type: 'value', name: 'cm', nameTextStyle: { fontSize: 11 }, axisLabel: { fontSize: 11 }, splitLine: { show: false } }
    ],
    series: [
      { name: '体重', type: 'line', smooth: true, symbolSize: 7, lineStyle: { width: 2.5 }, itemStyle: { color: '#C8452F' }, areaStyle: { color: 'rgba(200,69,47,.07)' }, data: pts.map(p => p.weight) },
      { name: '体脂率', type: 'line', smooth: true, symbolSize: 6, itemStyle: { color: '#E0A24A' }, data: pts.map(p => p.bodyFat) },
      { name: '肌肉量', type: 'line', smooth: true, symbolSize: 6, itemStyle: { color: '#2B3138' }, data: pts.map(p => p.muscle) },
      { name: '腰围', type: 'line', yAxisIndex: 1, smooth: true, symbolSize: 6, itemStyle: { color: '#7C8C7A' }, data: pts.map(p => p.waist) }
    ]
  }
})

onMounted(async () => {
  const me = await memberApi.mine()
  trend.value = await bodyTestApi.trend(me.id, 12)
})
</script>

<style scoped>
.top { display: grid; grid-template-columns: 1.6fr repeat(4, 1fr); gap: 11px; margin-bottom: 12px; }
.me { display: flex; align-items: center; gap: 12px; padding: 12px 16px; }
.me img { width: 46px; height: 46px; border-radius: 50%; object-fit: cover; }
.me b { font-size: 15px; }
.me .muted { font-size: 12px; }
.stat small { font-size: 12px; font-weight: 400; color: var(--t3); }
.stat .d.good { color: var(--ok); }
.stat .d.bad { color: var(--danger); }
.chart { margin-bottom: 12px; }
.eval { font-size: 12.5px; padding: 3px 10px; border-radius: 99px; background: #F3F1EC; color: var(--t2); }
.eval.ok { background: #EAF2EC; color: var(--ok); }
.eval.warn { background: var(--accent-l); color: var(--warn); }
.eval.bad { background: var(--brand-l); color: var(--brand-d); }
</style>
