<template>
  <div>
    <div class="card">
      <div class="card-h"><h2>角色与权限</h2><span class="muted">权限点决定按钮显隐，菜单决定侧边栏</span></div>
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="code" label="角色编码" width="120" />
        <el-table-column prop="name" label="角色名称" width="110" />
        <el-table-column prop="permissions" label="权限点" min-width="280">
          <template #default="{ row }">
            <span v-for="p in parse(row.permissions)" :key="p" class="chip s">{{ p }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="说明" min-width="260" show-overflow-tooltip />
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openAssign(row)">分配菜单</el-button>
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" :disabled="row.code === 'manager'" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑角色' : '新增角色'" width="520px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="角色编码"><el-input v-model="form.code" :disabled="!!form.id" placeholder="如 coach" /></el-form-item>
        <el-form-item label="角色名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="权限点">
          <el-input v-model="form.permissions" type="textarea" :rows="3" placeholder='JSON 数组，如 ["member:view","plan:edit"]' />
        </el-form-item>
        <el-form-item label="说明"><el-input v-model="form.remark" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="assignDlg" :title="`为「${current?.name}」分配菜单`" width="520px">
      <p class="muted tip">勾选后该角色登录即可在侧边栏看到对应菜单；菜单管理自身不参与分配。</p>
      <el-tree ref="treeRef" :data="tree" show-checkbox node-key="id" default-expand-all
               :props="{ label: 'name', children: 'children' }" class="mtree" />
      <template #footer>
        <el-button @click="assignDlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doAssign">保存分配</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { roleApi } from '@/api'

const rows = ref([])
const tree = ref([])
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const assignDlg = ref(false)
const current = ref(null)
const treeRef = ref(null)
const form = reactive({ id: null, code: '', name: '', permissions: '[]', remark: '' })

function parse(v) {
  if (!v) return []
  try {
    const arr = JSON.parse(v)
    return Array.isArray(arr) ? arr : []
  } catch (e) { return [] }
}

async function load() {
  loading.value = true
  try {
    rows.value = await roleApi.list()
  } finally {
    loading.value = false
  }
}

function openAdd() {
  Object.assign(form, { id: null, code: '', name: '', permissions: '[]', remark: '' })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, row)
  dlg.value = true
}

async function save() {
  saving.value = true
  try {
    if (form.id) await roleApi.update(form.id, form)
    else await roleApi.add(form)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除角色「${row.name}」？`, '提示', { type: 'warning' })
  await roleApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

async function openAssign(row) {
  current.value = row
  if (!tree.value.length) tree.value = await roleApi.menuTree()
  const d = await roleApi.menus(row.id)
  assignDlg.value = true
  // el-tree 挂载后再回填选中项，否则 ref 还是空的
  setTimeout(() => {
    if (treeRef.value) treeRef.value.setCheckedKeys(d.menuIds || [], false)
  }, 60)
}

async function doAssign() {
  const ids = treeRef.value.getCheckedKeys().concat(treeRef.value.getHalfCheckedKeys())
  saving.value = true
  try {
    await roleApi.assign(current.value.id, { menuIds: ids })
    ElMessage.success('菜单已更新，重新登录后生效')
    assignDlg.value = false
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.mtree { max-height: 380px; overflow: auto; border: 1px solid var(--line); border-radius: 10px; padding: 8px; }
.tip { font-size: 12.5px; margin: 0 0 10px; }
.chip { margin: 2px 4px 2px 0; }
</style>
