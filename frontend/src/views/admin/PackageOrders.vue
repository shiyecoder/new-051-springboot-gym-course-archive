<template>
  <div>
    <div class="filters">
      <el-input v-model="q.keyword" placeholder="课包编号" clearable @keyup.enter="load(1)" />
      <el-select v-model="q.status" placeholder="课包状态" clearable>
        <el-option label="有效" :value="1" /><el-option label="用完" :value="2" /><el-option label="过期" :value="3" />
      </el-select>
      <el-select v-model="q.coachId" placeholder="教练" clearable>
        <el-option v-for="c in coaches" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-button type="primary" @click="load(1)">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <div style="flex:1"></div>
      <el-button type="primary" plain @click="openBuy"><Icon name="plus" :size="15" /> 售出课包</el-button>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="packageNo" label="课包编号" width="132" />
        <el-table-column label="会员" min-width="150">
          <template #default="{ row }">
            <div class="who">
              <img class="avatar-s" :src="row.avatar" alt="">
              <div><b>{{ row.memberName }}</b><small>{{ row.productName }}</small></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="coachName" label="教练" width="90" />
        <el-table-column label="课时进度" min-width="170">
          <template #default="{ row }">
            <div class="pg">
              <div class="bar"><i :style="{ width: pct(row.usedSessions, row.totalSessions) + '%' }"></i></div>
              <span>{{ row.usedSessions }}/{{ row.totalSessions }} · 剩 {{ row.remainSessions }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="金额" width="104"><template #default="{ row }">{{ $money(row.amount) }}</template></el-table-column>
        <el-table-column label="有效期至" width="150">
          <template #default="{ row }">
            {{ $fmtDate(row.expireDate) }}
            <span v-if="row.expiring" class="st-warn">（{{ row.daysLeft }} 天）</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="88">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : row.status === 2 ? 'info' : 'warning'" size="small" effect="light">
              {{ { 1: '有效', 2: '用完', 3: '过期' }[row.status] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="购买时间" width="116"><template #default="{ row }">{{ $fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openRenew(row)">续费</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 个课包</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next"
                       @current-change="load()" @size-change="load(1)" background />
      </div>
    </div>

    <!-- 售出课包 -->
    <el-dialog v-model="dlg" title="售出课包" width="560px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="会员">
          <el-select v-model="form.memberId" filterable style="width:100%" placeholder="选择会员">
            <el-option v-for="m in members" :key="m.id" :label="`${m.name}（${m.memberNo}）`" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="课包产品">
          <el-select v-model="form.productId" style="width:100%" placeholder="选择产品" @change="onProduct">
            <el-option v-for="p in products" :key="p.id" :label="`${p.name} · ${p.totalSessions} 节 · ${p.price} 元`" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="教练">
          <el-select v-model="form.coachId" style="width:100%" placeholder="选择教练">
            <el-option v-for="c in coaches" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-alert :title="tip" type="info" :closable="false" show-icon />
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="buy">确认售出</el-button>
      </template>
    </el-dialog>

    <!-- 续费 -->
    <el-dialog v-model="renewDlg" title="续费续课" width="480px">
      <p class="muted" v-if="current">为 {{ current.memberName }} 的课包 {{ current.packageNo }} 追加课时，有效期顺延。</p>
      <el-form label-width="90px">
        <el-form-item label="续费产品">
          <el-select v-model="renewProduct" style="width:100%">
            <el-option v-for="p in products" :key="p.id" :label="`${p.name} · ${p.totalSessions} 节 · ${p.price} 元`" :value="p.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="renewDlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="renew">确认续费</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon.vue'
import { memberApi, packageApi, productApi, userApi } from '@/api'
import { pct } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const renewDlg = ref(false)
const current = ref(null)
const renewProduct = ref(null)
const members = ref([])
const products = ref([])
const coaches = ref([])
const q = reactive({ page: 1, size: 10, keyword: '', status: null, coachId: null })
const form = reactive({ memberId: null, productId: null, coachId: null })
const tip = computed(() => {
  const p = products.value.find(x => x.id === form.productId)
  if (!p) return '选择产品后自动生成课时账户，有效期按产品天数计算'
  return `${p.name}：${p.totalSessions} 节 / ${p.validDays} 天 / ¥${p.price}`
})

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await packageApi.page({ ...q })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''; q.status = null; q.coachId = null
  load(1)
}

function openBuy() {
  form.memberId = null; form.productId = null; form.coachId = null
  dlg.value = true
}

function onProduct(id) {
  const m = members.value.find(x => x.id === form.memberId)
  if (m && !form.coachId) form.coachId = m.coachId
}

async function buy() {
  if (!form.memberId || !form.productId) return ElMessage.warning('请选择会员与课包产品')
  if (!form.coachId) return ElMessage.warning('请选择教练')
  saving.value = true
  try {
    await packageApi.buy({ ...form })
    ElMessage.success('已售出，课时账户已生成')
    dlg.value = false
    load(1)
  } finally {
    saving.value = false
  }
}

function openRenew(row) {
  current.value = row
  renewProduct.value = row.productId
  renewDlg.value = true
}

async function renew() {
  saving.value = true
  try {
    await packageApi.renew(current.value.id, { productId: renewProduct.value })
    ElMessage.success('已续费，课时与有效期已顺延')
    renewDlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除课包 ${row.packageNo}？已有约课记录的课包不能删除。`, '提示', { type: 'warning' })
  await packageApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  members.value = await memberApi.options()
  products.value = await productApi.list(false)
  coaches.value = await userApi.coaches()
  load(1)
})
</script>

<style scoped>
.who { display: flex; align-items: center; gap: 8px; }
.who b { display: block; font-weight: 500; }
.who small { color: var(--t3); font-size: 11.5px; }
.pg { display: flex; flex-direction: column; gap: 3px; }
.pg span { font-size: 11.5px; color: var(--t2); }
</style>
