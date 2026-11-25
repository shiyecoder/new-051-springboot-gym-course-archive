<template>
  <div>
    <div class="filters">
      <el-select v-model="q.memberId" placeholder="选择会员" clearable filterable>
        <el-option v-for="m in members" :key="m.id" :label="`${m.name}（${m.memberNo}）`" :value="m.id" />
      </el-select>
      <el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD"
                      start-placeholder="开始日期" end-placeholder="结束日期" />
      <el-button type="primary" @click="load(1)">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <div style="flex:1"></div>
      <el-button type="primary" plain @click="openAdd"><Icon name="plus" :size="15" /> 录入体测</el-button>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="会员" min-width="150">
          <template #default="{ row }">
            <div class="who">
              <img class="avatar-s" :src="row.avatar" alt="">
              <div><b>{{ row.memberName }}</b><small>{{ row.goal }}</small></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="体测日期" width="116"><template #default="{ row }">{{ $fmtDate(row.testDate) }}</template></el-table-column>
        <el-table-column label="体重" width="90"><template #default="{ row }"><b class="num">{{ row.weight }}</b> kg</template></el-table-column>
        <el-table-column label="体脂率" width="90"><template #default="{ row }">{{ row.bodyFat }} %</template></el-table-column>
        <el-table-column label="肌肉量" width="95"><template #default="{ row }">{{ row.muscle }} kg</template></el-table-column>
        <el-table-column label="腰围" width="90"><template #default="{ row }">{{ row.waist }} cm</template></el-table-column>
        <el-table-column label="臀围" width="90"><template #default="{ row }">{{ row.hip }} cm</template></el-table-column>
        <el-table-column label="深蹲评估" width="96" align="center">
          <template #default="{ row }"><span :class="row.squatScore >= 80 ? 'st-ok' : 'st-warn'">{{ row.squatScore }}</span></template>
        </el-table-column>
        <el-table-column prop="coachName" label="记录教练" width="100" />
        <el-table-column prop="remark" label="教练点评" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openTrend(row.memberId)">对比图</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 条体测记录</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next"
                       @current-change="load()" @size-change="load(1)" background />
      </div>
    </div>

    <el-dialog v-model="dlg" title="录入体测" width="600px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="会员">
          <el-select v-model="form.memberId" filterable style="width:100%" placeholder="选择会员">
            <el-option v-for="m in members" :key="m.id" :label="`${m.name}（${m.memberNo}）`" :value="m.id" />
          </el-select>
        </el-form-item>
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
        <div class="tinfo">
          <b>{{ trend.member.name }}</b> · 目标 {{ trend.member.goal }} · 共 {{ (trend.points || []).length }} 次体测
          <span v-if="trend.evaluation" class="chip o">{{ trend.evaluation.text }}</span>
        </div>
        <EChart :option="trendOption" style="height:320px" />
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon.vue'
import EChart from '@/components/EChart.vue'
import { bodyTestApi, memberApi } from '@/api'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const trendDlg = ref(false)
const trend = ref(null)
const members = ref([])
const range = ref([])
const q = reactive({ page: 1, size: 10, memberId: null })
const form = reactive({ memberId: null, testDate: '', weight: '', bodyFat: '', muscle: '', waist: '', hip: '', squatScore: '', remark: '' })

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await bodyTestApi.page({
      ...q,
      startDate: range.value?.[0] || '',
      endDate: range.value?.[1] || ''
    })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function reset() {
  q.memberId = null
  range.value = []
  load(1)
}

function openAdd() {
  Object.assign(form, { memberId: null, testDate: new Date().toISOString().slice(0, 10), weight: '', bodyFat: '', muscle: '', waist: '', hip: '', squatScore: '', remark: '' })
  dlg.value = true
}

async function save() {
  if (!form.memberId || !form.weight) return ElMessage.warning('请选择会员并填写体重')
  saving.value = true
  try {
    await bodyTestApi.add({ ...form })
    ElMessage.success('已录入，对比图会自动更新')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除 ${row.memberName} ${$fmtDate(row.testDate)} 的体测记录？`, '提示', { type: 'warning' })
  await bodyTestApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

async function openTrend(memberId) {
  trend.value = await bodyTestApi.trend(memberId, 12)
  trendDlg.value = true
}

const trendOption = computed(() => {
  const pts = trend.value?.points || []
  const dates = pts.map(p => String(p.testDate).slice(5))
  return {
    grid: { left: 44, right: 46, top: 28, bottom: 26 },
    tooltip: { trigger: 'axis' },
    legend: { top: 0, textStyle: { fontSize: 11 } },
    xAxis: { type: 'category', data: dates, axisLabel: { fontSize: 11 }, axisTick: { show: false } },
    yAxis: [
      { type: 'value', name: 'kg / %', axisLabel: { fontSize: 11 }, splitLine: { lineStyle: { color: '#F0EBE4' } } },
      { type: 'value', name: 'cm', axisLabel: { fontSize: 11 }, splitLine: { show: false } }
    ],
    series: [
      { name: '体重', type: 'line', smooth: true, symbolSize: 6, itemStyle: { color: '#C8452F' }, data: pts.map(p => p.weight) },
      { name: '体脂率', type: 'line', smooth: true, symbolSize: 6, itemStyle: { color: '#E0A24A' }, data: pts.map(p => p.bodyFat) },
      { name: '肌肉量', type: 'line', smooth: true, symbolSize: 6, itemStyle: { color: '#2B3138' }, data: pts.map(p => p.muscle) },
      { name: '腰围', type: 'line', yAxisIndex: 1, smooth: true, symbolSize: 6, itemStyle: { color: '#7C8C7A' }, data: pts.map(p => p.waist) }
    ]
  }
})

onMounted(async () => {
  members.value = await memberApi.options()
  load(1)
})
</script>

<style scoped>
.who { display: flex; align-items: center; gap: 8px; }
.who b { display: block; font-weight: 500; }
.who small { color: var(--t3); font-size: 11.5px; }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 0 10px; }
.tinfo { margin-bottom: 10px; color: var(--t2); font-size: 13px; }
</style>
