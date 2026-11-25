<template>
  <div>
    <div class="card week">
      <div class="card-h">
        <h2>本周档期</h2>
        <el-button size="small" @click="shift(-7)">上一周</el-button>
        <el-button size="small" @click="shift(7)">下一周</el-button>
        <div class="sp"></div>
        <el-button type="primary" size="small" @click="batchDlg = true"><Icon name="plus" :size="14" /> 批量排班</el-button>
      </div>
      <div class="grid7">
        <div v-for="d in days" :key="d.date" class="day" :class="{ today: d.today }">
          <div class="dh"><b>{{ d.weekday }}</b><small>{{ d.label }}</small></div>
          <div class="slots">
            <div v-for="s in d.slots" :key="s.id" class="slot" :class="'s' + s.status" @click="toggle(s)">
              <span class="tm">{{ s.startTime }}</span>
              <span class="st">{{ { 1: '可约', 2: '已约', 3: '停课' }[s.status] }}</span>
            </div>
            <div v-if="!d.slots.length" class="none">无排班</div>
          </div>
        </div>
      </div>
      <p class="hint muted">点击时段可切换「可约 / 停课」；已约的时段不能停课，需先联系会员改约。</p>
    </div>

    <el-dialog v-model="batchDlg" title="批量排班" width="500px">
      <el-form label-width="90px">
        <el-form-item label="开始日期">
          <el-date-picker v-model="batch.startDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item label="连续天数"><el-input-number v-model="batch.days" :min="1" :max="30" /></el-form-item>
        <el-form-item label="时段">
          <el-checkbox-group v-model="batch.slots">
            <el-checkbox label="09:00-10:00" /><el-checkbox label="14:00-15:00" />
            <el-checkbox label="19:00-20:00" /><el-checkbox label="20:00-21:00" />
          </el-checkbox-group>
        </el-form-item>
        <el-alert title="已存在的时段会自动跳过，已有约课不受影响" type="info" :closable="false" show-icon />
      </el-form>
      <template #footer>
        <el-button @click="batchDlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doBatch">生成档期</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon.vue'
import { scheduleApi } from '@/api'
import { today } from '@/utils/format'

const slots = ref([])
const saving = ref(false)
const batchDlg = ref(false)
const startDate = ref(today())
const batch = reactive({ startDate: today(), days: 7, slots: ['09:00-10:00', '14:00-15:00', '19:00-20:00'] })

const days = computed(() => {
  const out = []
  const base = new Date(startDate.value.replace(/-/g, '/'))
  for (let i = 0; i < 7; i++) {
    const d = new Date(base.getTime() + i * 86400000)
    const iso = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
    out.push({
      date: iso,
      label: `${d.getMonth() + 1}/${d.getDate()}`,
      weekday: ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()],
      today: iso === today(),
      slots: slots.value.filter(s => s.workDate === iso).sort((a, b) => a.startTime.localeCompare(b.startTime))
    })
  }
  return out
})

async function load() {
  const me = JSON.parse(localStorage.getItem('user') || '{}')
  slots.value = await scheduleApi.week(me.id, startDate.value, 7)
}

function shift(n) {
  const d = new Date(startDate.value.replace(/-/g, '/'))
  d.setDate(d.getDate() + n)
  startDate.value = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
  load()
}

async function toggle(s) {
  if (s.booked > 0) return ElMessage.warning('该时段已有约课，不能停课')
  await scheduleApi.update(s.id, { ...s, status: s.status === 3 ? 1 : 3 })
  ElMessage.success(s.status === 3 ? '已恢复可约' : '已停课')
  load()
}

async function doBatch() {
  if (!batch.slots.length) return ElMessage.warning('请选择时段')
  saving.value = true
  try {
    const me = JSON.parse(localStorage.getItem('user') || '{}')
    const r = await scheduleApi.batch({ ...batch, coachId: me.id })
    ElMessage.success(`已生成 ${r.created} 个档期`)
    batchDlg.value = false
    startDate.value = batch.startDate
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.week { padding-bottom: 12px; }
.grid7 { display: grid; grid-template-columns: repeat(7, 1fr); gap: 9px; }
.day { background: #FAF8F4; border-radius: 11px; border: 1px solid var(--line); overflow: hidden; min-height: 190px; }
.day.today { border-color: var(--brand); background: #FDF5F2; }
.dh { padding: 7px 9px; border-bottom: 1px solid var(--line); display: flex; align-items: baseline; gap: 5px; }
.dh b { font-size: 13px; }
.dh small { color: var(--t3); font-size: 11px; }
.slots { padding: 7px; display: flex; flex-direction: column; gap: 5px; }
.slot { display: flex; align-items: center; justify-content: space-between; background: #fff; border: 1px solid var(--line); border-radius: 8px; padding: 5px 7px; font-size: 11.5px; cursor: pointer; }
.slot .tm { font-weight: 600; }
.slot .st { color: var(--t3); }
.slot.s1 { border-left: 3px solid var(--ok); }
.slot.s2 { background: #F3F1EC; border-left: 3px solid var(--steel); }
.slot.s2 .st { color: var(--steel); }
.slot.s3 { background: #FBF3F1; border-left: 3px solid var(--brand); }
.slot.s3 .st { color: var(--brand); }
.none { text-align: center; color: var(--t3); font-size: 11.5px; padding: 22px 0; }
.hint { font-size: 12px; margin: 10px 0 0; }
</style>
