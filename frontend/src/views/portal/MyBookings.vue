<template>
  <div class="wrap">
    <div class="sec-h">
      <h2>我的课程</h2><span class="sub">提前 4 小时取消不扣课，之后取消按爽约扣 1 节</span>
      <div class="sp"></div>
      <el-button type="primary" @click="$router.push('/portal/booking')">约一节课</el-button>
    </div>

    <div class="tabs">
      <span :class="{ on: tab === 'upcoming' }" @click="tab = 'upcoming'">待上课（{{ upcoming.length }}）</span>
      <span :class="{ on: tab === 'past' }" @click="tab = 'past'">历史课程（{{ past.length }}）</span>
    </div>

    <div class="list">
      <div v-for="c in tab === 'upcoming' ? upcoming : past" :key="c.id" class="card row">
        <div class="tm">
          <b>{{ $fmtDate(c.classTime) }}</b>
          <span>{{ $fmtTime(c.classTime) }}</span>
        </div>
        <img :src="c.avatar" alt="">
        <div class="info">
          <b>{{ c.coachName }} 私教课</b>
          <small>{{ c.bookingNo }} · {{ c.packageNo }} · 剩余 {{ c.remainSessions }} 节</small>
          <div v-if="c.coachNote" class="note">教练记录：{{ c.coachNote }}</div>
          <div v-if="c.cancelReason" class="note">取消原因：{{ c.cancelReason }}</div>
        </div>
        <el-tag :type="c.status === 0 ? 'warning' : c.status === 1 ? 'success' : c.status === 3 ? 'danger' : 'info'"
                size="small" effect="light">{{ { 0: '待上', 1: '已完成', 2: '已取消', 3: '爽约' }[c.status] }}</el-tag>
        <div class="act" v-if="c.status === 0">
          <div class="warn" v-if="c.cancelWillCharge">距开课不足 4 小时，取消将扣 1 节</div>
          <el-button size="small" @click="cancel(c)">取消约课</el-button>
        </div>
      </div>
      <div v-if="!(tab === 'upcoming' ? upcoming : past).length" class="card empty">
        {{ tab === 'upcoming' ? '暂时没有待上的课程' : '还没有历史课程' }}
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { bookingApi } from '@/api'

const list = ref([])
const tab = ref('upcoming')
const upcoming = computed(() => list.value.filter(c => c.status === 0).sort((a, b) => a.classTime.localeCompare(b.classTime)))
const past = computed(() => list.value.filter(c => c.status !== 0).sort((a, b) => b.classTime.localeCompare(a.classTime)))

async function load() {
  list.value = await bookingApi.mine()
}

async function cancel(c) {
  const msg = c.cancelWillCharge
    ? '距开课不足 4 小时，取消将按爽约处理并扣 1 节课时，确认取消？'
    : '距开课 4 小时以上，本次取消不扣课时，确认取消？'
  const { value } = await ElMessageBox.prompt(msg, '取消约课', {
    confirmButtonText: '确认取消',
    cancelButtonText: '再想想',
    inputPlaceholder: '取消原因（选填）',
    inputType: 'textarea'
  })
  const r = await bookingApi.cancel(c.id, { reason: value || '会员取消' })
  ElMessage.success(r.message)
  load()
}

onMounted(load)
</script>

<style scoped>
.tabs { display: flex; gap: 18px; margin-bottom: 12px; font-size: 13.5px; color: var(--t2); }
.tabs span { padding: 4px 0; border-bottom: 2px solid transparent; cursor: pointer; }
.tabs span.on { color: var(--brand); border-bottom-color: var(--brand); font-weight: 600; }
.list { display: flex; flex-direction: column; gap: 10px; }
.row { display: flex; align-items: center; gap: 14px; padding: 14px 16px; }
.tm { width: 96px; text-align: center; border-right: 1px solid var(--line); padding-right: 12px; }
.tm b { display: block; font-size: 13.5px; }
.tm span { color: var(--brand); font-size: 17px; font-weight: 600; }
.row img { width: 42px; height: 42px; border-radius: 50%; object-fit: cover; }
.info { flex: 1; min-width: 0; }
.info b { font-size: 14px; }
.info small { display: block; color: var(--t3); font-size: 11.5px; }
.note { font-size: 12px; color: var(--t2); margin-top: 3px; }
.act { text-align: right; }
.warn { font-size: 11.5px; color: var(--danger); margin-bottom: 4px; }
</style>
