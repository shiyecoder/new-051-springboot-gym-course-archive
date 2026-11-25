<template>
  <div>
    <div class="filters">
      <span class="muted">菜单按角色动态下发；「菜单管理」自身 visible=0，不会出现在侧边栏与分配树中</span>
      <div style="flex:1"></div>
      <el-button type="primary" plain @click="openAdd(null)"><Icon name="plus" :size="15" /> 新增菜单</el-button>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" row-key="id" default-expand-all
                :tree-props="{ children: 'children' }">
        <el-table-column prop="name" label="菜单名称" min-width="220" />
        <el-table-column prop="path" label="路由" min-width="180">
          <template #default="{ row }">{{ row.path || '（分组）' }}</template>
        </el-table-column>
        <el-table-column prop="icon" label="图标标识" width="130" />
        <el-table-column prop="sort" label="排序" width="80" align="center" />
        <el-table-column label="显示" width="86">
          <template #default="{ row }">
            <el-tag :type="row.visible === 1 ? 'success' : 'info'" size="small" effect="light">{{ row.visible === 1 ? '显示' : '隐藏' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openAdd(row)">加子菜单</el-button>
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑菜单' : '新增菜单'" width="520px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="上级菜单">
          <el-select v-model="form.parentId" style="width:100%">
            <el-option label="顶级菜单" :value="0" />
            <el-option v-for="m in flat" :key="m.id" :label="m.name" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="菜单名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="路由"><el-input v-model="form.path" placeholder="如 /members，分组可留空" /></el-form-item>
        <el-form-item label="图标标识"><el-input v-model="form.icon" placeholder="如 User / Calendar" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sort" :min="1" :max="99" /></el-form-item>
        <el-form-item label="是否显示">
          <el-radio-group v-model="form.visible"><el-radio :label="1">显示</el-radio><el-radio :label="0">隐藏</el-radio></el-radio-group>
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
import { menuApi } from '@/api'

const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const form = reactive({ id: null, parentId: 0, name: '', path: '', icon: '', sort: 10, visible: 1 })

const flat = computed(() => {
  const out = []
  const walk = list => list.forEach(m => { out.push({ id: m.id, name: m.name }); if (m.children) walk(m.children) })
  walk(rows.value)
  return out
})

async function load() {
  loading.value = true
  try { rows.value = await menuApi.tree() } finally { loading.value = false }
}

function openAdd(parent) {
  Object.assign(form, { id: null, parentId: parent ? parent.id : 0, name: '', path: '', icon: '', sort: 10, visible: 1 })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, { id: row.id, parentId: row.parentId, name: row.name, path: row.path || '', icon: row.icon || '', sort: row.sort, visible: row.visible })
  dlg.value = true
}

async function save() {
  if (!form.name) return ElMessage.warning('请填写菜单名称')
  saving.value = true
  try {
    if (form.id) await menuApi.update(form.id, form)
    else await menuApi.add(form)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除菜单「${row.name}」？`, '提示', { type: 'warning' })
  await menuApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
