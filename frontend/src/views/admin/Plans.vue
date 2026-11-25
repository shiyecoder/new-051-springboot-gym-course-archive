<template>
  <div>
    <div class="filters">
      <el-select v-model="q.coachId" placeholder="教练" clearable>
        <el-option v-for="c in coaches" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-select v-model="q.status" placeholder="计划状态" clearable>
        <el-option label="进行中" :value="1" /><el-option label="已完成" :value="2" />
      </el-select>
      <el-button type="primary" @click="load(1)">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <div style="flex:1"></div>
      <el-button type="primary" plain @click="openAdd"><Icon name="plus" :size="15" /> 制定计划</el-button>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="planNo" label="计划编号" width="124" />
        <el-table-column label="会员" min-width="150">
          <template #default="{ row }">
            <div class="who">
              <img class="avatar-s" :src="row.avatar" alt="">
              <div><b>{{ row.memberName }}</b><small>{{ row.goal }}</small></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="coachName" label="教练" width="90" />
        <el-table-column label="周期" width="180">
          <template #default="{ row }">
            {{ $fmtDate(row.cycleStart) }} 起 · {{ row.cycleWeeks }} 周
            <div class="muted">第 {{ row.currentWeek }}/{{ row.cycleWeeks }} 周</div>
          </template>
        </el-table-column>
        <el-table-column prop="target" label="阶段目标" min-width="220" show-overflow-tooltip />
        <el-table-column label="执行记录" width="90" align="center"><template #default="{ row }">{{ row.execCount }} 次</template></el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'warning' : 'success'" size="small" effect="light">
              {{ row.status === 1 ? '进行中' : '已完成' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openDetail(row)">查看</el-button>
              <el-button link type="primary" @click="openEdit(row)">调整</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 份训练计划</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next"
                       @current-change="load()" @size-change="load(1)" background />
      </div>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '调整训练计划' : '制定训练计划'" width="640px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="会员">
          <el-select v-model="form.memberId" filterable style="width:100%" @change="onMember">
            <el-option v-for="m in members" :key="m.id" :label="`${m.name}（${m.goal}）`" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="教练">
          <el-select v-model="form.coachId" style="width:100%">
            <el-option v-for="c in coaches" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <div class="two">
          <el-form-item label="周期开始">
            <el-date-picker v-model="form.cycleStart" type="date" value-format="YYYY-MM-DD" style="width:100%" />
          </el-form-item>
          <el-form-item label="周期周数"><el-input-number v-model="form.cycleWeeks" :min="1" :max="12" /></el-form-item>
        </div>
        <el-form-item label="阶段目标"><el-input v-model="form.target" placeholder="如：体脂率从 31% 降到 28%，保持力量" /></el-form-item>
        <el-form-item label="动作清单">
          <el-input v-model="actions" type="textarea" :rows="2" placeholder="用逗号分隔，如：高脚杯深蹲,哑铃卧推,坐姿划船,平板支撑" />
        </el-form-item>
        <el-form-item label="起始负荷">
          <el-input v-model="baseLoad" placeholder="如 20（每周递增 5kg，自重动作填 0）" />
        </el-form-item>
        <el-alert :title="preview" type="info" :closable="false" show-icon />
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存计划</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="drawer" title="训练计划详情" size="640px">
      <div v-if="detail">
        <h3 class="dt">{{ detail.memberName }} · {{ detail.cycleWeeks }} 周计划</h3>
        <p class="muted">{{ detail.target }}</p>
        <el-table :data="detail.weeks" size="small" style="margin-top:10px">
          <el-table-column label="周次" width="66"><template #default="{ row }">第 {{ row.week }} 周</template></el-table-column>
          <el-table-column prop="focus" label="重点" width="130" />
          <el-table-column label="动作与强度">
            <template #default="{ row }">
              <span v-for="(it, i) in row.items" :key="i" class="item">
                {{ it.name }} {{ it.sets }}×{{ it.reps }}<em v-if="it.load && it.load !== '自重'"> @{{ it.load }}</em>
              </span>
            </template>
          </el-table-column>
        </el-table>

        <h4 class="dh">执行记录</h4>
        <el-table :data="detail.executes" size="small">
          <el-table-column label="日期" width="106"><template #default="{ row }">{{ $fmtDate(row.execDate) }}</template></el-table-column>
          <el-table-column label="周次" width="66"><template #default="{ row }">第 {{ row.weekNo }} 周</template></el-table-column>
          <el-table-column prop="doneItems" label="完成动作" min-width="180" show-overflow-tooltip />
          <el-table-column label="完成度" width="80"><template #default="{ row }">{{ row.completion }}%</template></el-table-column>
          <el-table-column prop="coachNote" label="点评" min-width="140" show-overflow-tooltip />
        </el-table>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon.vue'
import { memberApi, planApi, userApi } from '@/api'
import { today } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const drawer = ref(false)
const detail = ref(null)
const members = ref([])
const coaches = ref([])
const actions = ref('高脚杯深蹲,哑铃卧推,坐姿划船,平板支撑')
const baseLoad = ref('20')
const q = reactive({ page: 1, size: 10, coachId: null, status: null })
const form = reactive({ id: null, memberId: null, coachId: null, cycleStart: today(), cycleWeeks: 4, target: '', status: 1 })

const preview = computed(() => {
  const names = actions.value.split(/[,，]/).map(s => s.trim()).filter(Boolean)
  return `将生成 ${form.cycleWeeks} 周 × ${names.length} 个动作，负荷按每周 +5kg 递进，可在详情里逐周核对`
})

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await planApi.page({ ...q })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function reset() {
  q.coachId = null; q.status = null
  load(1)
}

function openAdd() {
  Object.assign(form, { id: null, memberId: null, coachId: null, cycleStart: today(), cycleWeeks: 4, target: '', status: 1 })
  actions.value = '高脚杯深蹲,哑铃卧推,坐姿划船,平板支撑'
  baseLoad.value = '20'
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, row)
  actions.value = (row.weeks || []).length ? row.weeks[0].items.map(i => i.name).join(',') : '高脚杯深蹲,哑铃卧推,坐姿划船,平板支撑'
  dlg.value = true
  // 编辑时先取详情，回填动作清单
  planApi.detail(row.id).then(d => {
    actions.value = (d.weeks || []).length ? d.weeks[0].items.map(i => i.name).join(',') : actions.value
  })
}

function onMember(id) {
  const m = members.value.find(x => x.id === id)
  if (m && m.coachId && !form.coachId) form.coachId = m.coachId
}

function buildContent() {
  const names = actions.value.split(/[,，]/).map(s => s.trim()).filter(Boolean)
  const base = Number(baseLoad.value) || 0
  const phases = ['动作学习与适应', '负荷递进', '强度峰值', '减量巩固']
  const weeks = []
  for (let w = 1; w <= form.cycleWeeks; w++) {
    weeks.push({
      week: w,
      focus: phases[(w - 1) % 4],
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
  if (!form.coachId) return ElMessage.warning('请选择教练')
  if (!actions.value.trim()) return ElMessage.warning('请填写动作清单')
  saving.value = true
  try {
    const payload = { ...form, content: buildContent() }
    if (form.id) await planApi.update(form.id, payload)
    else await planApi.add(payload)
    ElMessage.success('计划已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function openDetail(row) {
  detail.value = await planApi.detail(row.id)
  drawer.value = true
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除计划 ${row.planNo}？`, '提示', { type: 'warning' })
  await planApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  members.value = await memberApi.options()
  coaches.value = await userApi.coaches()
  load(1)
})
</script>

<style scoped>
.who { display: flex; align-items: center; gap: 8px; }
.who b { display: block; font-weight: 500; }
.who small { color: var(--t3); font-size: 11.5px; }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 0 10px; }
.item { display: inline-block; background: #F7F4EF; border-radius: 6px; padding: 1px 7px; margin: 2px 4px 2px 0; font-size: 12px; }
.item em { font-style: normal; color: var(--brand); }
.dt { font-size: 17px; }
.dh { margin: 20px 0 8px; font-size: 14px; }
</style>
