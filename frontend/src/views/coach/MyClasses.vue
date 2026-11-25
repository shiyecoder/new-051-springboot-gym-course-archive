<template>
  <div>
    <div class="filters">
      <el-radio-group v-model="tab" @change="load">
        <el-radio-button :label="0">待上</el-radio-button>
        <el-radio-button :label="1">已完成</el-radio-button>
        <el-radio-button :label="3">爽约</el-radio-button>
        <el-radio-button :label="2">已取消</el-radio-button>
        <el-radio-button :label="null">全部</el-radio-button>
      </el-radio-group>
      <el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD"
                      start-placeholder="开始日期" end-placeholder="结束日期" />
      <el-button type="primary" @click="load(1)">查询</el-button>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="上课时间" width="150">
          <template #default="{ row }"><b class="num">{{ $fmt(row.classTime) }}</b></template>
        </el-table-column>
        <el-table-column label="会员" min-width="160">
          <template #default="{ row }">
            <div class="who">
              <img class="avatar-s" :src="row.avatar" alt="">
              <div><b>{{ row.memberName }}</b><small>{{ row.goals }} · {{ row.memberPhone }}</small></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="packageNo" label="课包" width="132" />
        <el-table-column label="剩余课时" width="92" align="center"><template #default="{ row }">{{ row.remainSessions }}</template></el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : row.status === 0 ? 'warning' : 'info'" size="small" effect="light">
              {{ { 0: '待上', 1: '已完成', 2: '已取消', 3: '爽约' }[row.status] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="coachNote" label="课后记录" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">{{ row.coachNote || row.cancelReason || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" type="primary" link @click="openFinish(row)">确认消课</el-button>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 节课</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next"
                       @current-change="load()" @size-change="load(1)" background />
      </div>
    </div>

    <el-dialog v-model="dlg" title="确认消课" width="460px">
      <div v-if="current" class="fc">
        <div><span class="muted">会员</span><b>{{ current.memberName }}</b></div>
        <div><span class="muted">时间</span><b>{{ $fmt(current.classTime) }}</b></div>
        <div><span class="muted">课包</span><b>{{ current.packageNo }}</b></div>
        <div><span class="muted">剩余</span><b>{{ current.remainSessions }} 节</b></div>
      </div>
      <el-input v-model="note" type="textarea" :rows="3" placeholder="课后记录会同步给会员" style="margin-top:10px" />
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="finish">确认消课</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { bookingApi } from '@/api'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const tab = ref(0)
const range = ref([])
const current = ref(null)
const note = ref('')
const q = reactive({ page: 1, size: 10 })

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await bookingApi.page({
      page: q.page, size: q.size, status: tab.value,
      startDate: range.value?.[0] || '', endDate: range.value?.[1] || ''
    })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function openFinish(row) {
  current.value = row
  note.value = ''
  dlg.value = true
}

async function finish() {
  saving.value = true
  try {
    const r = await bookingApi.finish(current.value.id, { coachNote: note.value })
    ElMessage.success(`${r.message}，剩余 ${r.remainSessions} 节`)
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(() => load(1))
</script>

<style scoped>
.who { display: flex; align-items: center; gap: 8px; }
.who b { display: block; font-weight: 500; }
.who small { color: var(--t3); font-size: 11.5px; }
.fc { display: grid; grid-template-columns: 1fr 1fr; gap: 8px 12px; font-size: 13px; }
.fc > div { display: flex; flex-direction: column; }
</style>
