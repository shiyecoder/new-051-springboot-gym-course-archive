<template>
  <div>
    <div class="filters">
      <el-select v-model="q.status" placeholder="上架状态" clearable>
        <el-option label="上架中" :value="1" /><el-option label="已下架" :value="0" />
      </el-select>
      <el-button type="primary" @click="load(1)">查询</el-button>
      <div style="flex:1"></div>
      <el-button type="primary" plain @click="openAdd"><Icon name="plus" :size="15" /> 新增课包</el-button>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="封面" width="86">
          <template #default="{ row }"><img class="thumb" :src="row.cover" alt=""></template>
        </el-table-column>
        <el-table-column label="课包名称" min-width="180">
          <template #default="{ row }">
            <b>{{ row.name }}</b>
            <div class="muted small">{{ row.code }} · {{ row.tags }}</div>
          </template>
        </el-table-column>
        <el-table-column label="节数" width="80" align="center"><template #default="{ row }">{{ row.totalSessions }} 节</template></el-table-column>
        <el-table-column label="售价" width="110"><template #default="{ row }"><b class="num">{{ $money(row.price) }}</b></template></el-table-column>
        <el-table-column label="单节均价" width="110"><template #default="{ row }">{{ $money(row.unitPrice) }}</template></el-table-column>
        <el-table-column label="有效期" width="100"><template #default="{ row }">{{ row.validDays }} 天</template></el-table-column>
        <el-table-column label="已售" width="80" align="center"><template #default="{ row }">{{ row.soldCount }}</template></el-table-column>
        <el-table-column prop="description" label="产品说明" min-width="240" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small" effect="light">{{ row.status === 1 ? '上架中' : '已下架' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="warning" @click="toggle(row)">{{ row.status === 1 ? '下架' : '上架' }}</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 个课包产品</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next"
                       @current-change="load()" @size-change="load(1)" background />
      </div>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑课包' : '新增课包'" width="660px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="课包名称"><el-input v-model="form.name" placeholder="如 减脂塑形 12 节" /></el-form-item>
        <div class="two">
          <el-form-item label="编码"><el-input v-model="form.code" placeholder="FAT-12" /></el-form-item>
          <el-form-item label="总节数"><el-input v-model="form.totalSessions" placeholder="12" /></el-form-item>
          <el-form-item label="售价 (元)"><el-input v-model="form.price" placeholder="3600" /></el-form-item>
          <el-form-item label="有效期 (天)"><el-input v-model="form.validDays" placeholder="90" /></el-form-item>
        </div>
        <el-form-item label="标签"><el-input v-model="form.tags" placeholder="12 节课 3 个月" /></el-form-item>
        <el-form-item label="封面图">
          <el-upload :action="UPLOAD_URL" :headers="headers" :show-file-list="false" :on-success="onCover" accept="image/*">
            <img v-if="form.cover" class="cover" :src="form.cover" alt="">
            <div v-else class="cover ph"><Icon name="plus" :size="18" /><span>上传封面</span></div>
          </el-upload>
        </el-form-item>
        <el-form-item label="产品说明">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="写清适用人群与训练方式" />
        </el-form-item>
        <el-form-item label="排序"><el-input v-model="form.sort" placeholder="数字越小越靠前" /></el-form-item>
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
import { productApi, UPLOAD_URL } from '@/api'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const q = reactive({ page: 1, size: 10, status: null })
const form = reactive({ id: null, name: '', code: '', totalSessions: '', price: '', validDays: '', tags: '', cover: '', description: '', sort: 99, status: 1 })
const headers = computed(() => ({ Authorization: 'Bearer ' + localStorage.getItem('token') }))

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await productApi.page({ ...q })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function openAdd() {
  Object.assign(form, { id: null, name: '', code: '', totalSessions: '', price: '', validDays: 90, tags: '', cover: '', description: '', sort: 99, status: 1 })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, row)
  dlg.value = true
}

function onCover(res) {
  if (res.code !== 200) return ElMessage.error(res.message || '上传失败')
  form.cover = res.data.url
}

async function save() {
  if (!form.name) return ElMessage.warning('请填写课包名称')
  saving.value = true
  try {
    if (form.id) await productApi.update(form.id, form)
    else await productApi.add(form)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  await productApi.update(row.id, { ...row, status: row.status === 1 ? 0 : 1 })
  ElMessage.success(row.status === 1 ? '已下架' : '已上架')
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除课包「${row.name}」？已产生订单的产品只能下架。`, '提示', { type: 'warning' })
  await productApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(() => load(1))
</script>

<style scoped>
.small { font-size: 11.5px; }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 0 10px; }
.cover { width: 132px; height: 96px; border-radius: 10px; object-fit: cover; display: block; }
.cover.ph { display: grid; place-items: center; gap: 4px; background: #F7F4EF; border: 1px dashed var(--line); color: var(--t3); font-size: 12px; }
</style>
