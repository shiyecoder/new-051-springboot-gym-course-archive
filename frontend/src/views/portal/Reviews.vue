<template>
  <div class="wrap">
    <div class="sec-h">
      <h2>我的评价</h2><span class="sub">上完课给教练打分，教练可在后台回复</span>
      <div class="sp"></div>
      <el-button type="primary" :disabled="!canReview" @click="open">写评价</el-button>
    </div>

    <div class="top">
      <div class="card avg">
        <div class="k">我的平均评分</div>
        <div class="v num">{{ avg }}<small>/ 5</small></div>
        <el-rate :model-value="Number(avg)" disabled size="small" />
        <div class="d">共 {{ list.length }} 条评价 · {{ replied }} 条已回复</div>
      </div>
      <div class="card dist">
        <div class="k">评分分布</div>
        <div class="row" v-for="s in [5, 4, 3, 2, 1]" :key="s">
          <span class="s">{{ s }} 星</span>
          <div class="b"><i :style="{ width: pct(dist[s] || 0, list.length) + '%' }"></i></div>
          <span class="n num">{{ dist[s] || 0 }}</span>
        </div>
      </div>
      <div class="card tip">
        <div class="k">评价建议</div>
        <p>写清训练感受与体测变化，教练复盘更有依据；只对已完成的课包内课程评分，不涉及金额与联系方式。</p>
      </div>
    </div>

    <div class="list">
      <div v-for="r in list" :key="r.id" class="card item">
        <div class="h">
          <div class="who">
            <b>{{ r.coachName }}</b>
            <el-rate :model-value="r.score" disabled size="small" />
          </div>
          <span class="tm">{{ $fmt(r.createTime) }}</span>
        </div>
        <p class="ct">{{ r.content }}</p>
        <div class="rp" v-if="r.reply">
          <span class="lbl">教练回复</span>
          <span class="txt">{{ r.reply }}</span>
          <span class="rt">{{ $fmt(r.replyTime) }}</span>
        </div>
        <div class="rp wait" v-else>教练暂未回复</div>
      </div>
      <div v-if="!list.length" class="card empty">还没有写过评价，完成一节课后可以给教练打分</div>
    </div>

    <el-dialog v-model="dlg" title="评价教练" width="500px">
      <el-form label-width="82px">
        <el-form-item label="课程">
          <el-select v-model="form.bookingId" placeholder="选择一节已完成的课" style="width:100%" @change="pick">
            <el-option v-for="b in finished" :key="b.id"
                       :label="`${$fmtDate(b.classTime)} ${$fmtTime(b.classTime)} · ${b.coachName}`" :value="b.id" />
          </el-select>
          <div class="hint" v-if="!finished.length">暂无已完成的课程，教练确认消课后才可评价</div>
        </el-form-item>
        <el-form-item label="教练">
          <el-input :model-value="form.coachName" disabled placeholder="由上方的课程带出" />
        </el-form-item>
        <el-form-item label="评分">
          <el-rate v-model="form.score" show-text :texts="['很差', '一般', '还行', '满意', '非常满意']" />
        </el-form-item>
        <el-form-item label="评价内容">
          <el-input v-model="form.content" type="textarea" :rows="4" maxlength="300" show-word-limit
                    placeholder="例如：动作纠正很细，体测后帮我调整了训练强度" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">提交评价</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { bookingApi, reviewApi } from '@/api'
import { pct } from '@/utils/format'

const list = ref([])
const finished = ref([])
const dlg = ref(false)
const saving = ref(false)
const form = ref({ bookingId: null, coachId: null, coachName: '', score: 5, content: '' })

const avg = computed(() => {
  if (!list.value.length) return '0.0'
  const t = list.value.reduce((s, r) => s + r.score, 0)
  return (Math.round(t * 10 / list.value.length) / 10).toFixed(1)
})
const replied = computed(() => list.value.filter(r => r.reply).length)
const dist = computed(() => {
  const d = {}
  for (const r of list.value) d[r.score] = (d[r.score] || 0) + 1
  return d
})
const canReview = computed(() => finished.value.length > 0)

async function load() {
  list.value = await reviewApi.mine()
  const bookings = await bookingApi.mine()
  // 已完成（教练确认消课）的课才能评价，且同一节课只评一次
  const used = new Set(list.value.map(r => r.bookingId).filter(Boolean))
  finished.value = bookings.filter(b => b.status === 1 && !used.has(b.id))
}

function open() {
  if (!finished.value.length) return ElMessage.warning('暂无已完成的课程可评价')
  form.value = { bookingId: null, coachId: null, coachName: '', score: 5, content: '' }
  dlg.value = true
}

function pick(id) {
  const b = finished.value.find(x => x.id === id)
  if (b) {
    form.value.coachId = b.coachId
    form.value.coachName = b.coachName
  }
}

async function submit() {
  if (!form.value.coachId) return ElMessage.warning('请先选择课程')
  if (!form.value.content.trim()) return ElMessage.warning('请填写评价内容')
  saving.value = true
  try {
    await reviewApi.add({
      coachId: form.value.coachId,
      score: form.value.score,
      content: form.value.content,
      bookingId: form.value.bookingId
    })
    ElMessage.success('评价已提交')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.top { display: grid; grid-template-columns: 1fr 1.25fr 1.35fr; gap: 12px; margin-bottom: 14px; }
.avg .k, .dist .k, .tip .k { font-size: 12px; color: var(--t3); margin-bottom: 6px; }
.avg .v { font-size: 30px; font-weight: 600; line-height: 1.1; color: var(--brand); }
.avg .v small { font-size: 13px; color: var(--t3); margin-left: 3px; font-weight: 400; }
.avg .d { font-size: 11.5px; color: var(--t3); margin-top: 4px; }
.dist .row { display: flex; align-items: center; gap: 8px; margin-bottom: 5px; }
.dist .s { font-size: 11.5px; color: var(--t2); width: 34px; }
.dist .b { flex: 1; height: 5px; border-radius: 4px; background: var(--steel-l); overflow: hidden; }
.dist .b i { display: block; height: 100%; background: var(--accent); }
.dist .n { font-size: 11.5px; color: var(--t3); width: 20px; text-align: right; }
.tip p { font-size: 12.5px; color: var(--t2); margin: 0; line-height: 1.75; }
.list { display: flex; flex-direction: column; gap: 10px; }
.item { padding: 15px 17px; }
.h { display: flex; align-items: center; gap: 10px; }
.who { display: flex; align-items: center; gap: 8px; }
.who b { font-size: 14px; }
.tm { margin-left: auto; font-size: 11.5px; color: var(--t3); }
.ct { font-size: 13px; color: var(--t1); margin: 8px 0 0; line-height: 1.75; }
.rp { margin-top: 10px; background: var(--steel-l); border-radius: 9px; padding: 8px 11px; font-size: 12.5px; display: flex; gap: 8px; align-items: baseline; }
.rp .lbl { color: var(--brand-d); font-weight: 600; flex: none; }
.rp .txt { flex: 1; color: var(--t2); }
.rp .rt { color: var(--t3); font-size: 11px; }
.rp.wait { color: var(--t3); background: #FAF7F3; }
.hint { font-size: 11.5px; color: var(--t3); }
</style>
