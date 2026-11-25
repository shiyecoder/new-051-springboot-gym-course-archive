<template>
  <div>
    <div class="filters">
      <el-input v-model="q.keyword" placeholder="账号 / 姓名 / 手机号" clearable @keyup.enter="load(1)" />
      <el-select v-model="q.roleCode" placeholder="角色" clearable>
        <el-option label="店长" value="manager" /><el-option label="私教" value="coach" /><el-option label="会员" value="member" />
      </el-select>
      <el-select v-model="q.status" placeholder="状态" clearable>
        <el-option label="正常" :value="1" /><el-option label="禁用" :value="0" />
      </el-select>
      <el-button type="primary" @click="load(1)">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <div style="flex:1"></div>
      <el-button type="primary" plain @click="openAdd"><Icon name="plus" :size="15" /> 新增账号</el-button>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="账号" min-width="170">
          <template #default="{ row }">
            <div class="who">
              <img class="avatar-s" :src="row.avatar" alt="">
              <div><b>{{ row.realName }}</b><small>{{ row.username }}</small></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column label="角色" width="92">
          <template #default="{ row }"><span class="chip" :class="{ o: row.roleCode === 'coach' }">{{ row.roleName }}</span></template>
        </el-table-column>
        <el-table-column v-if="showSessions" label="已完成课时" width="112" align="center">
          <template #default="{ row }">{{ row.roleCode === 'coach' ? row.finishedSessions : '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="88">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small" effect="light">{{ row.status === 1 ? '正常' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最后登录" width="150"><template #default="{ row }">{{ row.lastLoginAt ? $fmt(row.lastLoginAt) : '-' }}</template></el-table-column>
        <el-table-column label="创建时间" width="150"><template #default="{ row }">{{ $fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="warning" @click="resetPwd(row)">重置密码</el-button>
              <el-button v-if="row.roleCode !== 'manager'" link type="danger" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 个账号</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next"
                       @current-change="load()" @size-change="load(1)" background />
      </div>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑账号' : '新增账号'" width="540px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="登录账号">
          <el-input v-model="form.username" :disabled="!!form.id" placeholder="如 coach07 / member09" />
        </el-form-item>
        <el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.roleCode" style="width:100%">
            <el-option label="私教" value="coach" /><el-option label="会员" value="member" /><el-option label="店长" value="manager" />
          </el-select>
        </el-form-item>
        <el-form-item :label="form.id ? '重置密码' : '初始密码'">
          <el-input v-model="form.password" placeholder="留空则默认 123456" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status"><el-radio :label="1">正常</el-radio><el-radio :label="0">禁用</el-radio></el-radio-group>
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon.vue'
import { userApi } from '@/api'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const q = reactive({ page: 1, size: 10, keyword: '', roleCode: '', status: null })
const form = reactive({ id: null, username: '', realName: '', phone: '', roleCode: 'coach', password: '', status: 1 })
const showSessions = computed(() => !q.roleCode || q.roleCode === 'coach')

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await userApi.list({ ...q })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''; q.roleCode = ''; q.status = null
  load(1)
}

function openAdd() {
  Object.assign(form, { id: null, username: '', realName: '', phone: '', roleCode: 'coach', password: '', status: 1 })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, { ...row, password: '' })
  dlg.value = true
}

async function save() {
  if (!form.username || !form.realName) return ElMessage.warning('请填写账号与姓名')
  saving.value = true
  try {
    if (form.id) await userApi.update(form.id, form)
    else await userApi.add(form)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function resetPwd(row) {
  await ElMessageBox.confirm(`将 ${row.realName} 的密码重置为 123456？`, '重置密码', { type: 'warning' })
  const r = await userApi.reset(row.id)
  ElMessage.success('已重置为 ' + r.password)
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除账号「${row.username}」？`, '提示', { type: 'warning' })
  await userApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(() => load(1))
</script>

<style scoped>
.who { display: flex; align-items: center; gap: 8px; }
.who b { display: block; font-weight: 500; }
.who small { color: var(--t3); font-size: 11.5px; }
</style>
