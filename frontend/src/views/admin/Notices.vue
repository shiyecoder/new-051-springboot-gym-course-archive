<template>
  <div>
    <div class="filters">
      <el-input v-model="q.keyword" placeholder="公告标题" clearable @keyup.enter="load(1)" />
      <el-select v-model="q.status" placeholder="发布状态" clearable>
        <el-option label="草稿" :value="0" /><el-option label="已发布" :value="1" /><el-option label="已下线" :value="2" />
      </el-select>
      <el-button type="primary" @click="load(1)">查询</el-button>
      <div style="flex:1"></div>
      <el-button type="primary" plain @click="openAdd"><Icon name="plus" :size="15" /> 发布公告</el-button>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="title" label="标题" min-width="240" show-overflow-tooltip />
        <el-table-column label="推送对象" width="110">
          <template #default="{ row }">{{ { all: '全体', member: '仅会员', coach: '仅教练' }[row.targetRole] || '全体' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <el-tag :type="row.publishStatus === 1 ? 'success' : row.publishStatus === 0 ? 'info' : 'warning'" size="small" effect="light">
              {{ { 0: '草稿', 1: '已发布', 2: '已下线' }[row.publishStatus] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" width="150"><template #default="{ row }">{{ row.publishAt ? $fmt(row.publishAt) : '-' }}</template></el-table-column>
        <el-table-column label="创建时间" width="150"><template #default="{ row }">{{ $fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="warning" @click="toggle(row)">{{ row.publishStatus === 1 ? '下线' : '发布' }}</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 条公告</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next"
                       @current-change="load()" @size-change="load(1)" background />
      </div>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑公告' : '发布公告'" width="620px">
      <el-form :model="form" label-width="86px">
        <el-form-item label="标题"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="推送对象">
          <el-select v-model="form.targetRole" style="width:100%">
            <el-option label="全体" value="all" /><el-option label="仅会员" value="member" /><el-option label="仅教练" value="coach" />
          </el-select>
        </el-form-item>
        <el-form-item label="正文">
          <el-input v-model="form.content" type="textarea" :rows="6" placeholder="公告正文，会员端与教练端都会看到" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.publishStatus">
            <el-radio :label="0">存草稿</el-radio><el-radio :label="1">立即发布</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon.vue'
import { noticeApi } from '@/api'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const q = reactive({ page: 1, size: 10, keyword: '', status: null })
const form = reactive({ id: null, title: '', content: '', targetRole: 'all', publishStatus: 1 })

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await noticeApi.list({ ...q })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function openAdd() {
  Object.assign(form, { id: null, title: '', content: '', targetRole: 'all', publishStatus: 1 })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, row)
  dlg.value = true
}

async function save() {
  if (!form.title || !form.content) return ElMessage.warning('请填写标题与正文')
  saving.value = true
  try {
    if (form.id) await noticeApi.update(form.id, form)
    else await noticeApi.add(form)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  await noticeApi.update(row.id, { ...row, publishStatus: row.publishStatus === 1 ? 2 : 1 })
  ElMessage.success(row.publishStatus === 1 ? '已下线' : '已发布')
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除公告「${row.title}」？`, '提示', { type: 'warning' })
  await noticeApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(() => load(1))
</script>
