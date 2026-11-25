<template>
  <div class="wrap">
    <div class="sec-h">
      <h2>我的训练计划</h2><span class="sub">教练按目标制定，每次课后勾选完成项，复测后再调整</span>
      <div class="sp"></div>
      <el-button text @click="$router.push('/portal/body')">查看体测对比<Icon name="arrow" :size="12" /></el-button>
    </div>

    <div v-if="!list.length" class="card empty">
      教练还没有为你制定训练计划，可以先<a class="lnk" @click="$router.push('/portal/booking')">约一节课</a>做体测与目标沟通
    </div>

    <div class="plans">
      <div v-for="p in list" :key="p.id" class="card plan">
        <div class="ph">
          <div class="pl">
            <b>{{ p.planNo }}</b>
            <span class="chip" :class="p.status === 1 ? 'on' : ''">{{ p.status === 1 ? '执行中' : '已结束' }}</span>
          </div>
          <span class="goal" v-if="p.target">目标：{{ p.target }}</span>
        </div>

        <div class="meta">
          <div><span>带训教练</span><b>{{ p.coachName }}</b></div>
          <div><span>计划周期</span><b>{{ $fmtDate(p.cycleStart) }} 起 {{ p.cycleWeeks }} 周</b></div>
          <div><span>当前进度</span><b>第 {{ p.currentWeek }} / {{ p.cycleWeeks }} 周</b></div>
          <div><span>执行记录</span><b>{{ (p.executes || []).length }} 次</b></div>
        </div>

        <div class="bar"><i :style="{ width: pct(p.currentWeek, p.cycleWeeks) + '%' }"></i></div>

        <el-collapse v-model="opened[p.id]" class="weeks">
          <el-collapse-item v-for="w in (p.weeks || [])" :key="w.week" :name="p.id + '-' + w.week">
            <template #title>
              <span class="wt">第 {{ w.week }} 周</span>
              <span class="wf">{{ w.focus }}</span>
              <span class="wc">{{ (w.items || []).length }} 个动作</span>
            </template>
            <table class="items">
              <thead><tr><th>动作</th><th>组数</th><th>次数</th><th>重量 / 强度</th></tr></thead>
              <tbody>
                <tr v-for="(it, i) in w.items || []" :key="i">
                  <td>{{ it.name }}</td><td>{{ it.sets }}</td><td>{{ it.reps }}</td><td>{{ it.load }}</td>
                </tr>
              </tbody>
            </table>
          </el-collapse-item>
        </el-collapse>

        <div class="exec" v-if="(p.executes || []).length">
          <div class="ex-h">最近执行</div>
          <div class="ex" v-for="e in (p.executes || []).slice(0, 3)" :key="e.id">
            <span class="d">{{ $fmtDate(e.execDate) }}</span>
            <span class="w">第 {{ e.weekNo }} 周</span>
            <span class="c num">{{ e.completion }}%</span>
            <span class="t">{{ e.doneItems || '—' }}</span>
            <span class="n" v-if="e.coachNote">{{ e.coachNote }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import { planApi } from '@/api'
import { pct } from '@/utils/format'

const list = ref([])
const opened = reactive({})

async function load() {
  list.value = await planApi.mine()
  // 默认展开当前周所在的那一段，便于演示
  for (const p of list.value) {
    opened[p.id] = [p.id + '-' + (p.currentWeek || 1)]
  }
}

onMounted(load)
</script>

<style scoped>
.plans { display: flex; flex-direction: column; gap: 14px; }
.plan { padding: 16px 18px; }
.ph { display: flex; align-items: center; gap: 12px; }
.pl { display: flex; align-items: center; gap: 8px; }
.pl b { font-size: 15px; letter-spacing: .2px; }
.chip { font-size: 11px; padding: 1px 8px; border-radius: 20px; background: var(--steel-l); color: var(--t2); }
.chip.on { background: var(--brand-l); color: var(--brand-d); }
.goal { margin-left: auto; font-size: 12.5px; color: var(--t2); background: var(--accent-l); padding: 3px 10px; border-radius: 8px; }
.meta { display: flex; flex-wrap: wrap; gap: 26px; margin: 12px 0 10px; }
.meta div { display: flex; flex-direction: column; }
.meta span { font-size: 11.5px; color: var(--t3); }
.meta b { font-size: 13px; font-weight: 600; }
.bar { height: 6px; border-radius: 6px; background: var(--steel-l); overflow: hidden; }
.bar i { display: block; height: 100%; border-radius: 6px; background: linear-gradient(90deg, var(--brand), var(--accent)); }
.weeks { margin-top: 10px; border-top: 1px solid var(--line); }
.weeks :deep(.el-collapse-item__header) { height: 42px; border-bottom: 1px dashed var(--line); }
.weeks :deep(.el-collapse-item__wrap) { border-bottom: 1px dashed var(--line); }
.wt { font-size: 13px; font-weight: 600; width: 66px; flex: none; margin-right: 14px; }
.wf { font-size: 12.5px; color: var(--t2); flex: 1; }
.wc { font-size: 11.5px; color: var(--t3); margin-right: 12px; flex: none; }
.items { width: 100%; border-collapse: collapse; font-size: 12.5px; }
.items th { text-align: left; color: var(--t3); font-weight: 500; padding: 4px 0; font-size: 11.5px; }
.items td { padding: 6px 0; border-top: 1px solid #F3EFE9; }
.items th:nth-child(2), .items td:nth-child(2),
.items th:nth-child(3), .items td:nth-child(3) { width: 80px; }
.items th:nth-child(4), .items td:nth-child(4) { width: 130px; color: var(--brand-d); }
.exec { margin-top: 12px; padding-top: 10px; border-top: 1px solid var(--line); }
.ex-h { font-size: 12px; color: var(--t3); margin-bottom: 6px; }
.ex { display: flex; align-items: center; gap: 14px; font-size: 12.5px; padding: 3px 0; }
.ex .d { color: var(--t2); width: 92px; }
.ex .w { color: var(--t3); width: 56px; }
.ex .c { color: var(--ok); font-weight: 600; width: 44px; }
.ex .t { flex: 1; color: var(--t1); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.ex .n { color: var(--t3); font-size: 12px; max-width: 260px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
</style>
