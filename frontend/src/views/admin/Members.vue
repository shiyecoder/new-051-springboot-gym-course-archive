<template>
  <div>
    <div class="filters">
      <el-input v-model="q.keyword" placeholder="姓名 / 手机号 / 会员号" clearable @keyup.enter="load(1)" />
      <el-select v-model="q.goal" placeholder="训练目标" clearable>
        <el-option v-for="g in goals" :key="g.value" :label="g.label" :value="g.value" />
      </el-select>
      <el-select v-model="q.coachId" placeholder="责任教练" clearable>
        <el-option v-for="c in coaches" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-select v-model="q.status" placeholder="会员状态" clearable>
        <el-option label="在练" :value="1" /><el-option label="暂停" :value="2" /><el-option label="流失" :value="3" />
      </el-select>
      <el-button type="primary" @click="load(1)">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <div style="flex:1"></div>
      <el-button type="primary" plain @click="openAdd"><Icon name="plus" :size="15" /> 新增会员</el-button>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="会员" min-width="160">
          <template #default="{ row }">
            <div class="who">
              <img class="avatar-s" :src="row.avatar" alt="">
              <div>
                <b>{{ row.name }}</b>
                <small>{{ row.memberNo }}</small>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" min-width="120" />
        <el-table-column label="性别" width="70">
          <template #default="{ row }">{{ row.gender === 2 ? '女' : '男' }}</template>
        </el-table-column>
        <el-table-column label="目标" width="110">
          <template #default="{ row }"><span class="chip">{{ row.goal || '-' }}</span></template>
        </el-table-column>
        <el-table-column prop="height" label="身高" width="80">
          <template #default="{ row }">{{ row.height ? row.height + ' cm' : '-' }}</template>
        </el-table-column>
        <el-table-column prop="coachName" label="责任教练" width="100" />
        <el-table-column label="剩余课时" width="96" align="center">
          <template #default="{ row }">
            <b :class="row.remainSessions > 0 ? 'st-ok' : 'muted'">{{ row.remainSessions }}</b>
          </template>
        </el-table-column>
        <el-table-column label="最近体测" min-width="150">
          <template #default="{ row }">
            <span v-if="row.lastTestDate">{{ $fmtDate(row.lastTestDate) }} · {{ row.lastWeight }}kg / {{ row.lastBodyFat }}%</span>
            <span v-else class="muted">暂无</span>
          </template>
        </el-table-column>
        <el-table-column prop="joinDate" label="入会日期" width="110">
          <template #default="{ row }">{{ $fmtDate(row.joinDate) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="84">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : row.status === 2 ? 'warning' : 'info'" effect="light" size="small">
              {{ { 1: '在练', 2: '暂停', 3: '流失' }[row.status] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openDetail(row)">档案</el-button>
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 位会员</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next" @current-change="load()"
                       @size-change="load(1)" background />
      </div>
    </div>

    <!-- 新增 / 编辑 -->
    <el-dialog v-model="dlg" :title="form.id ? '编辑会员' : '新增会员'" width="560px">
      <el-form :model="form" label-width="86px">
        <el-form-item label="姓名"><el-input v-model="form.name" placeholder="会员真实姓名" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" placeholder="11 位手机号" /></el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="form.gender">
            <el-radio :label="1">男</el-radio><el-radio :label="2">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="身高 (cm)"><el-input v-model="form.height" placeholder="如 172" /></el-form-item>
        <el-form-item label="训练目标">
          <el-select v-model="form.goal" style="width:100%">
            <el-option v-for="g in goals" :key="g.value" :label="g.label" :value="g.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="责任教练">
          <el-select v-model="form.coachId" style="width:100%" clearable>
            <el-option v-for="c in coaches" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="入会日期">
          <el-date-picker v-model="form.joinDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width:100%">
            <el-option label="在练" :value="1" /><el-option label="暂停" :value="2" /><el-option label="流失" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <!-- 会员档案 -->
    <el-drawer v-model="drawer" title="会员档案" size="620px">
      <div v-if="detail" class="detail">
        <div class="dh">
          <img :src="detail.avatar" alt="">
          <div>
            <h3>{{ detail.name }} <span class="chip">{{ detail.goal }}</span></h3>
            <div class="meta">{{ detail.memberNo }} · {{ detail.phone }} · 责任教练 {{ detail.coachName }}</div>
            <div class="meta">入会 {{ $fmtDate(detail.joinDate) }} · 已完成 {{ detail.finishedCount }} 节课</div>
          </div>
        </div>

        <h4>体测记录（{{ (detail.bodyTests || []).length }} 次）</h4>
        <el-table :data="detail.bodyTests" size="small" max-height="240">
          <el-table-column label="日期" width="106"><template #default="{ row }">{{ $fmtDate(row.testDate) }}</template></el-table-column>
          <el-table-column prop="weight" label="体重" width="76"><template #default="{ row }">{{ row.weight }}kg</template></el-table-column>
          <el-table-column prop="bodyFat" label="体脂" width="72"><template #default="{ row }">{{ row.bodyFat }}%</template></el-table-column>
          <el-table-column prop="muscle" label="肌肉" width="78"><template #default="{ row }">{{ row.muscle }}kg</template></el-table-column>
          <el-table-column prop="waist" label="腰围" width="76"><template #default="{ row }">{{ row.waist }}cm</template></el-table-column>
          <el-table-column prop="squatScore" label="深蹲" width="66" />
          <el-table-column prop="remark" label="点评" min-width="120" show-overflow-tooltip />
        </el-table>

        <h4>课包（{{ (detail.packages || []).length }} 个）</h4>
        <el-table :data="detail.packages" size="small">
          <el-table-column prop="packageNo" label="编号" width="130" />
          <el-table-column label="课时" width="100"><template #default="{ row }">{{ row.usedSessions }}/{{ row.totalSessions }}</template></el-table-column>
          <el-table-column label="金额" width="100"><template #default="{ row }">{{ $money(row.amount) }}</template></el-table-column>
          <el-table-column label="有效期至" width="106"><template #default="{ row }">{{ $fmtDate(row.expireDate) }}</template></el-table-column>
          <el-table-column label="状态" width="80">
            <template #default="{ row }">{{ { 1: '有效', 2: '用完', 3: '过期' }[row.status] }}</template>
          </el-table-column>
        </el-table>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon.vue'
import { dictApi, memberApi, userApi } from '@/api'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const drawer = ref(false)
const detail = ref(null)
const goals = ref([])
const coaches = ref([])
const q = reactive({ page: 1, size: 10, keyword: '', goal: '', coachId: null, status: null })
const form = reactive({ id: null, name: '', phone: '', gender: 1, height: '', goal: '减脂', coachId: null, joinDate: '', status: 1, remark: '' })

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await memberApi.page({ ...q })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''; q.goal = ''; q.coachId = null; q.status = null
  load(1)
}

function openAdd() {
  Object.assign(form, { id: null, name: '', phone: '', gender: 1, height: '', goal: '减脂', coachId: null, joinDate: '', status: 1, remark: '' })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, row)
  dlg.value = true
}

async function save() {
  if (!form.name || !form.phone) return ElMessage.warning('请填写姓名与手机号')
  saving.value = true
  try {
    if (form.id) await memberApi.update(form.id, form)
    else await memberApi.add(form)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除会员「${row.name}」？删除后体测与课包记录仍会保留。`, '提示', { type: 'warning' })
  await memberApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

async function openDetail(row) {
  detail.value = await memberApi.detail(row.id)
  drawer.value = true
}

onMounted(async () => {
  goals.value = await dictApi.one('goal')
  coaches.value = await userApi.coaches()
  load(1)
})
</script>

<style scoped>
.who { display: flex; align-items: center; gap: 8px; }
.who b { display: block; font-weight: 500; }
.who small { color: var(--t3); font-size: 11.5px; }
.detail .dh { display: flex; gap: 14px; align-items: center; margin-bottom: 16px; }
.detail .dh img { width: 62px; height: 62px; border-radius: 50%; object-fit: cover; }
.detail h3 { font-size: 17px; display: flex; align-items: center; gap: 8px; }
.detail .meta { color: var(--t3); font-size: 12.5px; }
.detail h4 { margin: 18px 0 8px; font-size: 14px; }
</style>
