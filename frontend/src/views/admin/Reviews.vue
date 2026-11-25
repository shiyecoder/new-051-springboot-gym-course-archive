<template>
  <div>
    <div class="filters">
      <el-select v-model="q.coachId" placeholder="教练" clearable>
        <el-option v-for="c in coaches" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-select v-model="q.score" placeholder="评分" clearable>
        <el-option v-for="s in [5, 4, 3, 2, 1]" :key="s" :label="s + ' 分'" :value="s" />
      </el-select>
      <el-input v-model="q.keyword" placeholder="评价内容" clearable @keyup.enter="load(1)" />
      <el-button type="primary" @click="load(1)">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <div style="flex:1"></div>
      <span class="muted">整体满意度 {{ avg }} 分（{{ total }} 条）</span>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="会员" min-width="140">
          <template #default="{ row }">
            <div class="who">
              <img class="avatar-s" :src="row.avatar" alt="">
              <div><b>{{ row.memberName }}</b><small>{{ row.goal }}</small></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="coachName" label="教练" width="90" />
        <el-table-column label="评分" width="140">
          <template #default="{ row }">
            <el-rate :model-value="row.score" disabled size="small" />
          </template>
        </el-table-column>
        <el-table-column prop="content" label="评价内容" min-width="240" show-overflow-tooltip />
        <el-table-column prop="reply" label="教练回复" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">{{ row.reply || '—' }}</template>
        </el-table-column>
        <el-table-column label="评价时间" width="116"><template #default="{ row }">{{ $fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="操作" width="96" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openReply(row)">{{ row.reply ? '修改回复' : '回复' }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 条评价</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next"
                       @current-change="load()" @size-change="load(1)" background />
      </div>
    </div>

    <el-dialog v-model="dlg" title="回复评价" width="520px">
      <div v-if="current" class="quote">
        <div class="q-h">{{ current.memberName }} 对 {{ current.coachName }} 的评价 <el-rate :model-value="current.score" disabled size="small" /></div>
        <p>{{ current.content }}</p>
      </div>
      <el-input v-model="replyText" type="textarea" :rows="3" placeholder="回复会展示在门户的评价区" />
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doReply">提交回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { reviewApi, userApi } from '@/api'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const current = ref(null)
const replyText = ref('')
const coaches = ref([])
const q = reactive({ page: 1, size: 10, coachId: null, score: null, keyword: '' })
const avg = computed(() => {
  if (!rows.value.length) return '-'
  return (rows.value.reduce((s, r) => s + r.score, 0) / rows.value.length).toFixed(1)
})

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await reviewApi.page({ ...q })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function reset() {
  q.coachId = null; q.score = null; q.keyword = ''
  load(1)
}

function openReply(row) {
  current.value = row
  replyText.value = row.reply || ''
  dlg.value = true
}

async function doReply() {
  if (!replyText.value.trim()) return ElMessage.warning('请填写回复内容')
  saving.value = true
  try {
    await reviewApi.reply(current.value.id, { reply: replyText.value })
    ElMessage.success('已回复')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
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
.quote { background: #F8F5F0; border-radius: 10px; padding: 12px 14px; margin-bottom: 12px; }
.quote .q-h { font-size: 12.5px; color: var(--t2); display: flex; align-items: center; gap: 6px; }
.quote p { margin: 6px 0 0; }
</style>
