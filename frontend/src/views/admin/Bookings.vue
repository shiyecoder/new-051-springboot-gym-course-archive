<template>
  <div>
    <div class="filters">
      <el-input v-model="q.keyword" placeholder="预约号" clearable @keyup.enter="load(1)" />
      <el-select v-model="q.status" placeholder="课程状态" clearable>
        <el-option label="待上" :value="0" /><el-option label="已完成" :value="1" />
        <el-option label="已取消" :value="2" /><el-option label="爽约" :value="3" />
      </el-select>
      <el-select v-model="q.coachId" placeholder="教练" clearable>
        <el-option v-for="c in coaches" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD"
                      start-placeholder="开始日期" end-placeholder="结束日期" />
      <el-button type="primary" @click="load(1)">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="bookingNo" label="预约号" width="132" />
        <el-table-column label="会员" min-width="140">
          <template #default="{ row }">
            <div class="who">
              <img class="avatar-s" :src="row.avatar" alt="">
              <div><b>{{ row.memberName }}</b><small>{{ row.goals }}</small></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="coachName" label="教练" width="90" />
        <el-table-column label="上课时间" width="150">
          <template #default="{ row }">
            <b class="num">{{ $fmt(row.classTime) }}</b>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="tagType(row.status)" size="small" effect="light">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="剩余课时" width="92" align="center">
          <template #default="{ row }">{{ row.remainSessions }}</template>
        </el-table-column>
        <el-table-column prop="coachNote" label="教练课后记录" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">{{ row.coachNote || row.cancelReason || '-' }}</template>
        </el-table-column>
        <el-table-column label="下单时间" width="116"><template #default="{ row }">{{ $fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button v-if="row.status === 0" link type="primary" @click="openFinish(row)">消课</el-button>
              <el-button v-if="row.status === 0" link type="warning" @click="cancel(row)">取消</el-button>
              <el-button link type="primary" @click="detail(row)">详情</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 条约课</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next"
                       @current-change="load()" @size-change="load(1)" background />
      </div>
    </div>

    <el-dialog v-model="dlg" title="确认消课" width="460px">
      <div v-if="current" class="fc">
        <div><span class="muted">会员</span><b>{{ current.memberName }}</b></div>
        <div><span class="muted">教练</span><b>{{ current.coachName }}</b></div>
        <div><span class="muted">时间</span><b>{{ $fmt(current.classTime) }}</b></div>
        <div><span class="muted">课包</span><b>{{ current.packageNo }}</b></div>
      </div>
      <el-form label-width="80px" style="margin-top:12px">
        <el-form-item label="课后记录">
          <el-input v-model="note" type="textarea" :rows="3" placeholder="如：深蹲 4×8，重量上调 2.5kg，动作稳定" />
        </el-form-item>
      </el-form>
      <el-alert title="确认后扣 1 节课时，课包用完会自动置为「用完」" type="warning" :closable="false" show-icon />
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="finish">确认消课</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="infoDlg" title="约课详情" width="520px">
      <div v-if="current" class="fc">
        <div><span class="muted">预约号</span><b>{{ current.bookingNo }}</b></div>
        <div><span class="muted">会员</span><b>{{ current.memberName }}（{{ current.memberPhone }}）</b></div>
        <div><span class="muted">教练</span><b>{{ current.coachName }}</b></div>
        <div><span class="muted">时间</span><b>{{ $fmt(current.classTime) }}</b></div>
        <div><span class="muted">状态</span><b>{{ statusText(current.status) }}</b></div>
        <div><span class="muted">消课时间</span><b>{{ current.finishTime ? $fmt(current.finishTime) : '-' }}</b></div>
        <div class="full"><span class="muted">课后记录</span><b>{{ current.coachNote || '-' }}</b></div>
        <div class="full" v-if="current.cancelReason"><span class="muted">取消原因</span><b>{{ current.cancelReason }}</b></div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { bookingApi, userApi } from '@/api'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const infoDlg = ref(false)
const current = ref(null)
const note = ref('')
const range = ref([])
const coaches = ref([])
const q = reactive({ page: 1, size: 10, keyword: '', status: null, coachId: null })

function statusText(s) {
  return { 0: '待上', 1: '已完成', 2: '已取消', 3: '爽约' }[s] || '-'
}
function tagType(s) {
  return { 0: 'warning', 1: 'success', 2: 'info', 3: 'danger' }[s] || 'info'
}

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await bookingApi.page({
      ...q, startDate: range.value?.[0] || '', endDate: range.value?.[1] || ''
    })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''; q.status = null; q.coachId = null; range.value = []
  load(1)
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

async function cancel(row) {
  await ElMessageBox.confirm(`取消 ${row.memberName} 的这节课？距开课不足 4 小时将按爽约扣 1 节。`, '取消约课', { type: 'warning' })
  const r = await bookingApi.cancel(row.id, { reason: '店长代取消' })
  ElMessage.success(r.message)
  load()
}

function detail(row) {
  current.value = row
  infoDlg.value = true
}

onMounted(async () => {
  coaches.value = await userApi.coaches()
  load(1)
})
</script>

<style scoped>
.who { display: flex; align-items: center; gap: 8px; }
.who b { display: block; font-weight: 500; }
.who small { color: var(--t3); font-size: 11.5px; }
.fc { display: grid; grid-template-columns: 1fr 1fr; gap: 9px 14px; font-size: 13px; }
.fc > div { display: flex; flex-direction: column; }
.fc .full { grid-column: 1 / -1; }
.fc b { font-weight: 500; }
</style>
