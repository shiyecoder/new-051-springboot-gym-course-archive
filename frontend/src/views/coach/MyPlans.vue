<template>
  <div>
    <div class="filters">
      <el-radio-group v-model="tab" @change="load">
        <el-radio-button :label="1">进行中</el-radio-button>
        <el-radio-button :label="2">已完成</el-radio-button>
        <el-radio-button :label="null">全部</el-radio-button>
      </el-radio-group>
      <div style="flex:1"></div>
      <el-button type="primary" plain @click="openAdd"><Icon name="plus" :size="15" /> 制定计划</el-button>
    </div>

    <div v-loading="loading" class="list">
      <div v-for="p in rows" :key="p.id" class="card plan">
        <div class="ph">
          <img :src="p.avatar" alt="">
          <div class="pi">
            <b>{{ p.memberName }} <span class="chip">{{ p.goal }}</span></b>
            <small>{{ $fmtDate(p.cycleStart) }} 起 · {{ p.cycleWeeks }} 周 · 第 {{ p.currentWeek }} 周 · 已执行 {{ p.execCount }} 次</small>
          </div>
          <div class="pt">{{ p.target }}</div>
          <el-button size="small" type="primary" plain @click="openExec(p)">记录执行</el-button>
        </div>
        <div class="weeks">
          <div v-for="w in (p.weeks || []).slice(0, 4)" :key="w.week" class="wk">
            <div class="wh">第 {{ w.week }} 周 · {{ w.focus }}</div>
            <div class="items">
              <span v-for="(it, i) in w.items" :key="i">{{ it.name }} {{ it.sets }}×{{ it.reps }}<em v-if="it.load !== '自重'"> @{{ it.load }}</em></span>
            </div>
          </div>
        </div>
      </div>
      <div v-if="!rows.length && !loading" class="card empty">还没有训练计划，点右上角为会员制定一份</div>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '调整计划' : '制定训练计划'" width="640px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="会员">
          <el-select v-model="form.memberId" filterable style="width:100%">
            <el-option v-for="m in members" :key="m.id" :label="`${m.name}（${m.goal}）`" :value="m.id" />
          </el-select>
        </el-form-item>
        <div class="two">
          <el-form-item label="周期开始">
            <el-date-picker v-model="form.cycleStart" type="date" value-format="YYYY-MM-DD" style="width:100%" />
          </el-form-item>
          <el-form-item label="周期周数"><el-input-number v-model="form.cycleWeeks" :min="1" :max="12" /></el-form-item>
        </div>
        <el-form-item label="阶段目标"><el-input v-model="form.target" placeholder="如：腰围减少 4cm，每周 3 次有氧" /></el-form-item>
        <el-form-item label="动作清单">
          <el-input v-model="actions" type="textarea" :rows="2" placeholder="逗号分隔，如：高脚杯深蹲,哑铃卧推,坐姿划船,平板支撑" />
        </el-form-item>
        <el-form-item label="起始负荷"><el-input v-model="baseLoad" placeholder="如 20，自重动作填 0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存计划</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="execDlg" title="记录本次课的执行情况" width="560px">
      <p class="muted" v-if="current">为 {{ current.memberName }} 的第 {{ exec.weekNo }} 周计划勾选完成项</p>
      <el-form label-width="90px">
        <el-form-item label="周次"><el-input-number v-model="exec.weekNo" :min="1" :max="12" /></el-form-item>
        <el-form-item label="完成动作"><el-input v-model="exec.doneItems" type="textarea" :rows="2" placeholder="逗号分隔，如：高脚杯深蹲,哑铃卧推,坐姿划船" /></el-form-item>
        <el-form-item label="完成度"><el-slider v-model="exec.completion" :max="100" show-input /></el-form-item>
        <el-form-item label="点评"><el-input v-model="exec.coachNote" type="textarea" :rows="2" placeholder="动作质量、负荷调整建议" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="execDlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doExec">提交记录</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon.vue'
import { memberApi, planApi } from '@/api'
import { today } from '@/utils/format'

const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const execDlg = ref(false)
const tab = ref(1)
const current = ref(null)
const members = ref([])
const actions = ref('高脚杯深蹲,哑铃卧推,坐姿划船,平板支撑')
const baseLoad = ref('20')
const form = reactive({ id: null, memberId: null, cycleStart: today(), cycleWeeks: 4, target: '', status: 1 })
const exec = reactive({ weekNo: 1, doneItems: '', completion: 100, coachNote: '' })

async function load() {
  loading.value = true
  try {
    const d = await planApi.page({ page: 1, size: 50, status: tab.value })
    rows.value = d.records
    // 列表只带周次摘要，动作清单按需取详情
    for (const p of rows.value) {
      if (!p.weeks) {
        const detail = await planApi.detail(p.id)
        p.weeks = detail.weeks
      }
    }
  } finally {
    loading.value = false
  }
}

function openAdd() {
  Object.assign(form, { id: null, memberId: null, cycleStart: today(), cycleWeeks: 4, target: '', status: 1 })
  actions.value = '高脚杯深蹲,哑铃卧推,坐姿划船,平板支撑'
  baseLoad.value = '20'
  dlg.value = true
}

function buildContent() {
  const names = actions.value.split(/[,，]/).map(s => s.trim()).filter(Boolean)
  const base = Number(baseLoad.value) || 0
  const phases = ['动作学习与适应', '负荷递进', '强度峰值', '减量巩固']
  const weeks = []
  for (let w = 1; w <= form.cycleWeeks; w++) {
    weeks.push({
      week: w, focus: phases[(w - 1) % 4],
      items: names.map((n, i) => ({
        name: n, sets: i === 0 ? 4 : 3, reps: i === 0 ? '8-10' : '12',
        load: base ? `${base + (w - 1) * 5}kg` : '自重'
      }))
    })
  }
  return JSON.stringify(weeks)
}

async function save() {
  if (!form.memberId) return ElMessage.warning('请选择会员')
  if (!actions.value.trim()) return ElMessage.warning('请填写动作清单')
  saving.value = true
  try {
    await planApi.add({ ...form, content: buildContent() })
    ElMessage.success('计划已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

function openExec(p) {
  current.value = p
  exec.weekNo = p.currentWeek
  exec.doneItems = (p.weeks?.[0]?.items || []).slice(0, 3).map(i => i.name).join(',')
  exec.completion = 100
  exec.coachNote = ''
  execDlg.value = true
}

async function doExec() {
  saving.value = true
  try {
    await planApi.execute(current.value.id, { ...exec })
    ElMessage.success('执行记录已保存，会员端可见')
    execDlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  const me = JSON.parse(localStorage.getItem('user') || '{}')
  const d = await memberApi.page({ page: 1, size: 50, coachId: me.id })
  members.value = d.records
  load()
})
</script>

<style scoped>
.list { display: flex; flex-direction: column; gap: 12px; }
.plan { padding: 14px 16px; }
.ph { display: flex; align-items: center; gap: 12px; }
.ph img { width: 40px; height: 40px; border-radius: 50%; object-fit: cover; }
.pi { min-width: 180px; }
.pi b { display: flex; align-items: center; gap: 6px; font-size: 14.5px; }
.pi small { color: var(--t3); font-size: 12px; }
.pt { flex: 1; color: var(--t2); font-size: 13px; }
.weeks { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; margin-top: 12px; }
.wk { background: #FAF8F4; border-radius: 9px; padding: 8px 10px; }
.wh { font-size: 12px; color: var(--brand); font-weight: 600; margin-bottom: 4px; }
.items { display: flex; flex-direction: column; gap: 2px; font-size: 11.5px; color: var(--t2); }
.items em { font-style: normal; color: var(--steel); }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 0 10px; }
</style>
