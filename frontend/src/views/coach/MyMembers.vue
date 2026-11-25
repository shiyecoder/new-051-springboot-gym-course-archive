<template>
  <div>
    <div class="filters">
      <el-input v-model="q.keyword" placeholder="姓名 / 手机号" clearable @keyup.enter="load(1)" />
      <el-button type="primary" @click="load(1)">查询</el-button>
      <div style="flex:1"></div>
      <span class="muted">只显示分配给你的会员</span>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="会员" min-width="160">
          <template #default="{ row }">
            <div class="who">
              <img class="avatar-s" :src="row.avatar" alt="">
              <div><b>{{ row.name }}</b><small>{{ row.memberNo }}</small></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column label="目标" width="110"><template #default="{ row }"><span class="chip">{{ row.goal }}</span></template></el-table-column>
        <el-table-column label="剩余课时" width="96" align="center">
          <template #default="{ row }"><b :class="row.remainSessions > 0 ? 'st-ok' : 'st-danger'">{{ row.remainSessions }}</b></template>
        </el-table-column>
        <el-table-column label="最近体测" min-width="190">
          <template #default="{ row }">
            <span v-if="row.lastTestDate">{{ $fmtDate(row.lastTestDate) }} · {{ row.lastWeight }}kg / 体脂 {{ row.lastBodyFat }}%</span>
            <span v-else class="muted">还没有体测记录</span>
          </template>
        </el-table-column>
        <el-table-column label="入会" width="110"><template #default="{ row }">{{ $fmtDate(row.joinDate) }}</template></el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openTest(row)">录体测</el-button>
              <el-button link type="primary" @click="openTrend(row)">对比图</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 位会员</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next"
                       @current-change="load()" @size-change="load(1)" background />
      </div>
    </div>

    <el-dialog v-model="dlg" title="录入体测" width="600px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="会员"><el-input :model-value="current?.name" disabled /></el-form-item>
        <el-form-item label="体测日期">
          <el-date-picker v-model="form.testDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <div class="two">
          <el-form-item label="体重 kg"><el-input v-model="form.weight" /></el-form-item>
          <el-form-item label="体脂率 %"><el-input v-model="form.bodyFat" /></el-form-item>
          <el-form-item label="肌肉量 kg"><el-input v-model="form.muscle" /></el-form-item>
          <el-form-item label="腰围 cm"><el-input v-model="form.waist" /></el-form-item>
          <el-form-item label="臀围 cm"><el-input v-model="form.hip" /></el-form-item>
          <el-form-item label="深蹲评估"><el-input v-model="form.squatScore" placeholder="0-100" /></el-form-item>
        </div>
        <el-form-item label="教练点评"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="trendDlg" title="体测对比" width="760px">
      <div v-if="trend">
        <div class="tinfo"><b>{{ trend.member.name }}</b> · {{ trend.member.goal }} · {{ (trend.points || []).length }} 次体测
          <span v-if="trend.evaluation" class="chip o">{{ trend.evaluation.text }}</span></div>
        <EChart :option="trendOption" style="height:320px" />
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import EChart from '@/components/EChart.vue'
import { bodyTestApi, memberApi } from '@/api'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const trendDlg = ref(false)
const trend = ref(null)
const current = ref(null)
const q = reactive({ page: 1, size: 10, keyword: '', coachId: null })
const form = reactive({ memberId: null, testDate: '', weight: '', bodyFat: '', muscle: '', waist: '', hip: '', squatScore: '', remark: '' })

async function load(page) {
  if (page) q.page = page
  const me = JSON.parse(localStorage.getItem('user') || '{}')
  q.coachId = me.id
  loading.value = true
  try {
    const d = await memberApi.page({ ...q })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function openTest(row) {
  current.value = row
  Object.assign(form, {
    memberId: row.id, testDate: new Date().toISOString().slice(0, 10),
    weight: row.lastWeight || '', bodyFat: row.lastBodyFat || '', muscle: '', waist: '', hip: '', squatScore: '', remark: ''
  })
  dlg.value = true
}

async function save() {
  if (!form.weight) return ElMessage.warning('请填写体重')
  saving.value = true
  try {
    await bodyTestApi.add({ ...form })
    ElMessage.success('体测已录入，会员端可看到对比图')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function openTrend(row) {
  trend.value = await bodyTestApi.trend(row.id, 12)
  trendDlg.value = true
}

const trendOption = computed(() => {
  const pts = trend.value?.points || []
  return {
    grid: { left: 44, right: 46, top: 28, bottom: 26 },
    tooltip: { trigger: 'axis' },
    legend: { top: 0, textStyle: { fontSize: 11 } },
    xAxis: { type: 'category', data: pts.map(p => String(p.testDate).slice(5)), axisLabel: { fontSize: 11 }, axisTick: { show: false } },
    yAxis: [
      { type: 'value', axisLabel: { fontSize: 11 }, splitLine: { lineStyle: { color: '#F0EBE4' } } },
      { type: 'value', axisLabel: { fontSize: 11 }, splitLine: { show: false } }
    ],
    series: [
      { name: '体重', type: 'line', smooth: true, symbolSize: 6, itemStyle: { color: '#C8452F' }, data: pts.map(p => p.weight) },
      { name: '体脂率', type: 'line', smooth: true, symbolSize: 6, itemStyle: { color: '#E0A24A' }, data: pts.map(p => p.bodyFat) },
      { name: '肌肉量', type: 'line', smooth: true, symbolSize: 6, itemStyle: { color: '#2B3138' }, data: pts.map(p => p.muscle) },
      { name: '腰围', type: 'line', yAxisIndex: 1, smooth: true, symbolSize: 6, itemStyle: { color: '#7C8C7A' }, data: pts.map(p => p.waist) }
    ]
  }
})

onMounted(() => load(1))
</script>

<style scoped>
.who { display: flex; align-items: center; gap: 8px; }
.who b { display: block; font-weight: 500; }
.who small { color: var(--t3); font-size: 11.5px; }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 0 10px; }
.tinfo { margin-bottom: 10px; color: var(--t2); font-size: 13px; }
</style>
