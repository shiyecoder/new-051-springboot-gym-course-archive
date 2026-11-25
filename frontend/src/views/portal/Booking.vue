<template>
  <div class="wrap">
    <div class="sec-h"><h2>约课</h2><span class="sub">先选教练，再挑档期，最后确认用哪个课包</span></div>

    <el-steps :active="step" simple class="steps">
      <el-step title="选教练" />
      <el-step title="选时段" />
      <el-step title="确认课包" />
    </el-steps>

    <!-- 第一步：教练 -->
    <div v-if="step === 0" class="coaches">
      <div v-for="c in coaches" :key="c.id" class="pcard co" @click="pickCoach(c)">
        <img :src="c.avatar" :alt="c.name">
        <div class="b">
          <div class="cn">{{ c.name }}<span class="score"><Icon name="star" :size="12" />{{ c.score }}</span></div>
          <div class="muted small">擅长 {{ c.specialty }} · 空档 {{ c.freeSlots }}</div>
        </div>
      </div>
    </div>

    <!-- 第二步：时段 -->
    <div v-else-if="step === 1" class="card">
      <div class="card-h">
        <h2>{{ coach?.name }} 的可约时段</h2>
        <div class="sp"></div>
        <el-button size="small" @click="step = 0">换教练</el-button>
      </div>
      <div v-if="slots.length" class="days">
        <div v-for="g in grouped" :key="g.date" class="day">
          <div class="dh">{{ g.date }} <span class="muted">{{ g.weekday }}</span></div>
          <div class="ss">
            <span v-for="s in g.slots" :key="s.id" class="s"
                  :class="{ on: picked?.id === s.id }" @click="picked = s">
              {{ s.startTime }}
            </span>
          </div>
        </div>
      </div>
      <div v-else class="empty">这位教练未来 7 天没有空闲时段，换一位试试</div>
      <div class="foot">
        <span class="muted">选中的时段：<b>{{ picked ? picked.classTime : '未选择' }}</b></span>
        <div class="sp"></div>
        <el-button type="primary" :disabled="!picked" @click="step = 2">下一步</el-button>
      </div>
    </div>

    <!-- 第三步：课包 -->
    <div v-else class="card">
      <div class="card-h"><h2>选择要扣课的课包</h2><div class="sp"></div>
        <el-button size="small" @click="step = 1">上一步</el-button>
      </div>
      <div class="pkgs">
        <div v-for="p in useable" :key="p.id" class="pkg" :class="{ on: pkgId === p.id }" @click="pkgId = p.id">
          <div class="pt">{{ p.productName }}</div>
          <div class="pm">剩 {{ p.remainSessions }} 节 / 共 {{ p.totalSessions }} 节</div>
          <div class="pd">有效期至 {{ $fmtDate(p.expireDate) }}</div>
          <div class="pbar"><i :style="{ width: pct(p.usedSessions, p.totalSessions) + '%' }"></i></div>
        </div>
      </div>
      <div v-if="!useable.length" class="empty">没有可用课包，先去<a class="lnk" @click="$router.push('/portal/packages')">课包商城</a>购买</div>

      <div class="confirm" v-if="pkgId">
        <div class="cf">
          <span class="muted">教练</span><b>{{ coach?.name }}</b>
          <span class="muted">时间</span><b>{{ picked?.classTime }}</b>
          <span class="muted">课包</span><b>{{ useable.find(p => p.id === pkgId)?.productName }}</b>
        </div>
        <el-alert title="提前 4 小时以上取消不扣课，之后取消按爽约扣 1 节" type="warning" :closable="false" show-icon />
        <el-button type="primary" size="large" :loading="saving" @click="submit">确认约课</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon.vue'
import { bookingApi, packageApi, publicApi } from '@/api'
import { pct, weekday } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const step = ref(0)
const coaches = ref([])
const coach = ref(null)
const slots = ref([])
const picked = ref(null)
const packages = ref([])
const pkgId = ref(null)
const saving = ref(false)

const grouped = computed(() => {
  const map = new Map()
  for (const s of slots.value) {
    const key = String(s.workDate)
    if (!map.has(key)) map.set(key, { date: key, weekday: weekday(key), slots: [] })
    map.get(key).slots.push(s)
  }
  return Array.from(map.values()).sort((a, b) => a.date.localeCompare(b.date))
})

const useable = computed(() => packages.value.filter(p => p.status === 1 && p.remainSessions > 0))

async function pickCoach(c) {
  coach.value = c
  slots.value = await bookingApi.slots(c.id)
  picked.value = null
  step.value = 1
}

async function submit() {
  saving.value = true
  try {
    await bookingApi.create({ packageId: pkgId.value, classTime: picked.value.classTime })
    ElMessage.success('约课成功，记得提前 10 分钟到店')
    router.push('/portal/my-bookings')
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  coaches.value = await publicApi.coaches()
  packages.value = await packageApi.mine()
  const cid = Number(route.query.coachId)
  if (cid) {
    const c = coaches.value.find(x => x.id === cid)
    if (c) await pickCoach(c)
  }
})
</script>

<style scoped>
.steps { margin-bottom: 16px; background: #fff; border-radius: 12px; padding: 6px 10px; }
.coaches { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; }
.co img { width: 100%; aspect-ratio: 1/1; object-fit: cover; display: block; }
.cn { display: flex; justify-content: space-between; font-size: 15px; font-weight: 600; }
.score { display: inline-flex; align-items: center; gap: 3px; font-size: 12px; color: var(--warn); }
.small { font-size: 12px; margin-top: 3px; }
.days { display: flex; flex-direction: column; gap: 10px; }
.day { display: flex; gap: 14px; align-items: flex-start; padding: 8px 0; border-bottom: 1px dashed var(--line); }
.dh { width: 150px; font-size: 13px; font-weight: 500; padding-top: 5px; }
.ss { display: flex; flex-wrap: wrap; gap: 8px; flex: 1; }
.s { border: 1px solid var(--line); border-radius: 9px; padding: 5px 14px; font-size: 13px; cursor: pointer; }
.s:hover { border-color: var(--brand); color: var(--brand); }
.s.on { background: var(--brand); border-color: var(--brand); color: #fff; }
.foot { display: flex; align-items: center; margin-top: 14px; }
.pkgs { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }
.pkg { border: 1px solid var(--line); border-radius: 12px; padding: 12px 14px; cursor: pointer; }
.pkg.on { border-color: var(--brand); box-shadow: 0 0 0 3px rgba(200, 69, 47, .08); }
.pt { font-size: 14px; font-weight: 600; }
.pm { font-size: 12.5px; color: var(--t2); margin: 3px 0; }
.pd { font-size: 11.5px; color: var(--t3); margin-bottom: 7px; }
.pbar { height: 5px; border-radius: 99px; background: #EFEAE3; overflow: hidden; }
.pbar i { display: block; height: 100%; background: var(--brand); }
.confirm { margin-top: 18px; padding-top: 14px; border-top: 1px dashed var(--line); display: flex; align-items: center; gap: 16px; }
.cf { display: flex; gap: 8px; align-items: baseline; flex: 1; font-size: 13px; }
.lnk { color: var(--brand); cursor: pointer; margin: 0 3px; }
</style>
