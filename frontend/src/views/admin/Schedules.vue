<template>
  <div>
    <div class="filters">
      <el-select v-model="q.coachId" placeholder="教练" clearable>
        <el-option v-for="c in coaches" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD"
                      start-placeholder="开始日期" end-placeholder="结束日期" />
      <el-button type="primary" @click="load(1)">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <div style="flex:1"></div>
      <el-button type="primary" plain @click="batchDlg = true"><Icon name="calendar" :size="15" /> 批量排班</el-button>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="coachName" label="教练" width="96" />
        <el-table-column label="日期" width="150">
          <template #default="{ row }">{{ $fmtDate(row.workDate) }} <span class="muted">{{ row.weekday }}</span></template>
        </el-table-column>
        <el-table-column label="时段" width="130">
          <template #default="{ row }"><b class="num">{{ row.startTime }} - {{ row.endTime }}</b></template>
        </el-table-column>
        <el-table-column label="容量 / 已约" width="110" align="center">
          <template #default="{ row }">{{ row.booked }} / {{ row.capacity }}</template>
        </el-table-column>
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : row.status === 2 ? 'info' : 'warning'" size="small" effect="light">
              {{ { 1: '可约', 2: '已满', 3: '停课' }[row.status] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" :disabled="row.status === 2" @click="stop(row)">
                {{ row.status === 3 ? '恢复' : '停课' }}
              </el-button>
              <el-button link type="danger" :disabled="row.booked > 0" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 个时段</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next"
                       @current-change="load()" @size-change="load(1)" background />
      </div>
    </div>

    <el-dialog v-model="batchDlg" title="批量排班" width="520px">
      <el-form label-width="90px">
        <el-form-item label="教练">
          <el-select v-model="batch.coachId" style="width:100%">
            <el-option v-for="c in coaches" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始日期">
          <el-date-picker v-model="batch.startDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item label="连续天数">
          <el-input-number v-model="batch.days" :min="1" :max="30" />
        </el-form-item>
        <el-form-item label="时段">
          <el-checkbox-group v-model="batch.slots">
            <el-checkbox label="09:00-10:00" />
            <el-checkbox label="14:00-15:00" />
            <el-checkbox label="19:00-20:00" />
            <el-checkbox label="20:00-21:00" />
          </el-checkbox-group>
        </el-form-item>
        <el-alert title="已存在的时段会自动跳过，不会覆盖已有的约课" type="info" :closable="false" show-icon />
      </el-form>
      <template #footer>
        <el-button @click="batchDlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doBatch">生成档期</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon.vue'
import { scheduleApi, userApi } from '@/api'
import { today } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const batchDlg = ref(false)
const range = ref([])
const coaches = ref([])
const q = reactive({ page: 1, size: 10, coachId: null })
const batch = reactive({ coachId: null, startDate: today(), days: 7, slots: ['09:00-10:00', '14:00-15:00', '19:00-20:00'] })

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await scheduleApi.page({
      ...q, startDate: range.value?.[0] || '', endDate: range.value?.[1] || ''
    })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function reset() {
  q.coachId = null
  range.value = []
  load(1)
}

async function stop(row) {
  await scheduleApi.update(row.id, { ...row, status: row.status === 3 ? 1 : 3 })
  ElMessage.success(row.status === 3 ? '已恢复可约' : '已停课')
  load()
}

async function remove(row) {
  await ElMessageBox.confirm('确认删除该时段？', '提示', { type: 'warning' })
  await scheduleApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

async function doBatch() {
  if (!batch.coachId) return ElMessage.warning('请选择教练')
  if (!batch.slots.length) return ElMessage.warning('请至少选择一个时段')
  saving.value = true
  try {
    const r = await scheduleApi.batch({ ...batch })
    ElMessage.success(`已生成 ${r.created} 个档期`)
    batchDlg.value = false
    load(1)
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  coaches.value = await userApi.coaches()
  load(1)
})
</script>
