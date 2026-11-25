<template>
  <div class="wb">
    <div class="kpi">
      <div class="stat"><div class="k">今日课程</div><div class="v">{{ w.todayClasses || 0 }}</div><div class="d">共 {{ w.todayClasses || 0 }} 节</div></div>
      <div class="stat o"><div class="k">待消课</div><div class="v">{{ w.pendingFinish || 0 }}</div><div class="d">上完课记得确认</div></div>
      <div class="stat g"><div class="k">本月已消课</div><div class="v">{{ w.monthFinished || 0 }}</div><div class="d">节</div></div>
      <div class="stat b"><div class="k">我的会员</div><div class="v">{{ w.myMembers || 0 }}</div><div class="d">在练人数</div></div>
      <div class="stat p"><div class="k">课程评分</div><div class="v">{{ w.avgScore || '-' }}</div><div class="d">会员评价均分</div></div>
      <div class="stat"><div class="k">进行中计划</div><div class="v">{{ w.planCount || 0 }}</div><div class="d">份</div></div>
    </div>

    <div class="grid">
      <div class="card">
        <div class="card-h">
          <h2>今日课程</h2>
          <div class="sp"></div>
          <span class="muted">{{ todayText }}</span>
        </div>
        <div v-if="classes.length" class="clist">
          <div v-for="c in classes" :key="c.id" class="crow">
            <div class="tm">
              <b>{{ $fmtTime(c.classTime) }}</b>
              <small>{{ c.durationMin }} 分钟</small>
            </div>
            <img :src="c.avatar" alt="">
            <div class="who">
              <b>{{ c.memberName }}</b>
              <small>{{ c.goals }} · {{ c.packageNo }} · 剩 {{ c.remainSessions }} 节</small>
            </div>
            <el-tag :type="c.status === 0 ? 'warning' : 'success'" size="small" effect="light">{{ c.status === 0 ? '待上' : '已完成' }}</el-tag>
            <el-button v-if="c.status === 0" type="primary" size="small" @click="openFinish(c)">确认消课</el-button>
            <el-button v-else size="small" disabled>已消课</el-button>
          </div>
        </div>
        <div v-else class="empty">今天没有排课，可以去「我的档期」放几个时段</div>
      </div>

      <div class="card">
        <div class="card-h"><h2>我的会员</h2><div class="sp"></div>
          <router-link to="/my-members" class="more">全部<Icon name="arrow" :size="13" /></router-link>
        </div>
        <div class="mlist">
          <div v-for="m in members" :key="m.id" class="mrow">
            <img :src="m.avatar" alt="">
            <div class="mi">
              <b>{{ m.name }}</b>
              <small>{{ m.goal }} · 剩 {{ m.remainSessions }} 节 · 最近体测 {{ m.lastTestDate ? $fmtDate(m.lastTestDate) : '无' }}</small>
            </div>
            <span class="wgt">{{ m.lastWeight ? m.lastWeight + 'kg' : '—' }}</span>
          </div>
        </div>
        <div v-if="!members.length" class="empty">还没有分配给你的会员</div>
      </div>
    </div>

    <el-dialog v-model="dlg" title="确认消课" width="460px">
      <div v-if="current" class="fc">
        <div><span class="muted">会员</span><b>{{ current.memberName }}</b></div>
        <div><span class="muted">时间</span><b>{{ $fmt(current.classTime) }}</b></div>
        <div><span class="muted">课包</span><b>{{ current.packageNo }}</b></div>
        <div><span class="muted">剩余</span><b>{{ current.remainSessions }} 节</b></div>
      </div>
      <el-input v-model="note" type="textarea" :rows="3" placeholder="课后记录：今天练了什么、负荷与状态" style="margin-top:10px" />
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="finish">确认消课</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon.vue'
import { bookingApi, memberApi, statApi } from '@/api'

const w = ref({})
const classes = ref([])
const members = ref([])
const dlg = ref(false)
const saving = ref(false)
const current = ref(null)
const note = ref('')

const todayText = computed(() => {
  const d = new Date()
  const wk = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()]
  return `${d.getMonth() + 1} 月 ${d.getDate()} 日 ${wk}`
})

async function load() {
  w.value = await statApi.workbench()
  classes.value = await bookingApi.today()
  // 只展示自己名下的会员（直接按 coachId 过滤，避免先分页再前端筛导致漏人）
  const me = JSON.parse(localStorage.getItem('user') || '{}')
  const d = await memberApi.page({ page: 1, size: 8, status: 1, coachId: me.id })
  members.value = d.records
}

function openFinish(c) {
  current.value = c
  note.value = ''
  dlg.value = true
}

async function finish() {
  saving.value = true
  try {
    const r = await bookingApi.finish(current.value.id, { coachNote: note.value })
    ElMessage.success(`${r.message}，剩余 ${r.remainSessions} 节`)
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.wb { display: flex; flex-direction: column; height: calc(100vh - 90px); }
.kpi { display: grid; grid-template-columns: repeat(6, 1fr); gap: 11px; margin-bottom: 12px; }
.grid { flex: 1; min-height: 0; display: grid; grid-template-columns: 1.25fr 1fr; gap: 12px; }
.grid > .card { display: flex; flex-direction: column; min-height: 0; }
.clist { display: flex; flex-direction: column; overflow: auto; min-height: 0; }
.crow { display: flex; align-items: center; gap: 12px; padding: 11px 0; border-bottom: 1px dashed var(--line); }
.crow:last-child { border-bottom: 0; }
.tm { width: 62px; }
.tm b { font-size: 16px; color: var(--brand); display: block; }
.tm small { font-size: 11px; color: var(--t3); }
.crow img { width: 38px; height: 38px; border-radius: 50%; object-fit: cover; }
.crow .who { flex: 1; min-width: 0; }
.crow .who b { display: block; font-weight: 500; }
.crow .who small { color: var(--t3); font-size: 12px; }
.mrow { display: flex; align-items: center; gap: 10px; padding: 9px 0; border-bottom: 1px dashed var(--line); }
.mlist { overflow: auto; min-height: 0; }
.mrow:last-child { border-bottom: 0; }
.mrow img { width: 34px; height: 34px; border-radius: 50%; object-fit: cover; }
.mi { flex: 1; min-width: 0; }
.mi b { display: block; font-weight: 500; font-size: 13.5px; }
.mi small { color: var(--t3); font-size: 11.5px; }
.wgt { font-size: 13px; color: var(--steel); font-variant-numeric: tabular-nums; }
.more { display: flex; align-items: center; gap: 2px; font-size: 12.5px; color: var(--t3); }
.fc { display: grid; grid-template-columns: 1fr 1fr; gap: 8px 12px; font-size: 13px; }
.fc > div { display: flex; flex-direction: column; }
</style>
