<template>
  <div>
    <div class="filters">
      <el-input v-model="q.keyword" placeholder="操作描述 / 操作人" clearable @keyup.enter="load(1)" />
      <el-select v-model="q.module" placeholder="模块" clearable>
        <el-option v-for="m in modules" :key="m" :label="m" :value="m" />
      </el-select>
      <el-button type="primary" @click="load(1)">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="时间" width="150"><template #default="{ row }">{{ $fmt(row.createTime) }}</template></el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="96" />
        <el-table-column prop="module" label="模块" width="110" />
        <el-table-column prop="action" label="操作" min-width="200" />
        <el-table-column label="请求" min-width="240">
          <template #default="{ row }">
            <span class="method">{{ row.requestMethod }}</span>
            <span class="uri">{{ row.requestUri }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="ip" label="IP" width="130" />
        <el-table-column label="耗时" width="86"><template #default="{ row }">{{ row.costMs }} ms</template></el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 条日志 · AOP 统一记录后台写操作</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next"
                       @current-change="load()" @size-change="load(1)" background />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { logApi } from '@/api'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const q = reactive({ page: 1, size: 10, keyword: '', module: '' })
const modules = ['会员档案', '体测记录', '课包订单', '课包定价', '约课记录', '教练排期', '训练计划', '课程评价', '公告管理', '账号管理', '角色管理', '菜单管理']

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await logApi.list({ ...q })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''; q.module = ''
  load(1)
}

onMounted(() => load(1))
</script>

<style scoped>
.method { font-size: 11px; background: var(--steel-l); color: var(--steel); border-radius: 5px; padding: 1px 6px; margin-right: 8px; }
.uri { font-size: 12.5px; color: var(--t2); }
</style>
