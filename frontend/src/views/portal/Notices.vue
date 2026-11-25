<template>
  <div class="wrap">
    <div class="sec-h">
      <h2>健身公告</h2><span class="sub">营业时间调整、团课安排与体测通知</span>
    </div>

    <div class="layout">
      <div class="list">
        <div v-for="n in list" :key="n.id" class="card item" :class="{ on: current && current.id === n.id }" @click="open(n)">
          <span class="pin" v-if="n.targetRole === 'member'">会员</span>
          <span class="pin coach" v-else-if="n.targetRole === 'coach'">教练</span>
          <div class="h">
            <b>{{ n.title }}</b>
            <span class="tm">{{ $fmtDate(n.publishAt || n.createTime) }}</span>
          </div>
          <p class="ex">{{ plain(n.content).slice(0, 68) }}{{ plain(n.content).length > 68 ? '…' : '' }}</p>
        </div>
        <div v-if="!list.length" class="card empty">暂时没有公告</div>
        <div class="pager">
          <el-pagination background small layout="prev, pager, next" :total="total" :page-size="size"
                         :current-page="page" @current-change="turn" />
        </div>
      </div>

      <div class="card detail">
        <template v-if="current">
          <div class="dh">
            <h3>{{ current.title }}</h3>
            <span class="tm">{{ $fmt(current.publishAt || current.createTime) }}</span>
          </div>
          <div class="divider"></div>
          <div class="body" v-html="html(current.content)"></div>
        </template>
        <div v-else class="empty">选择左侧的公告查看全文</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { publicApi } from '@/api'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 8
const current = ref(null)

function plain(html) {
  return String(html || '').replace(/<[^>]+>/g, '').replace(/\s+/g, ' ').trim()
}
/** 公告正文按纯文本换行渲染，避免演示数据里的富文本标签直接显示 */
function html(text) {
  return String(text || '')
    .replace(/<script[\s\S]*?<\/script>/gi, '')
    .replace(/<(?!\/?(p|br|b|strong|ul|ol|li|h4)\b)[^>]+>/gi, '')
    .replace(/\n/g, '<br>')
}

async function load() {
  const r = await publicApi.notices({ page: page.value, size })
  list.value = r.records || []
  total.value = r.total || 0
  if (!current.value && list.value.length) current.value = list.value[0]
}

function turn(p) {
  page.value = p
  current.value = null
  load()
}

function open(n) {
  current.value = n
}

onMounted(load)
</script>

<style scoped>
.layout { display: grid; grid-template-columns: 1fr 1.35fr; gap: 14px; align-items: start; }
.list { display: flex; flex-direction: column; gap: 9px; }
.item { padding: 13px 15px; cursor: pointer; position: relative; transition: box-shadow .15s; }
.item:hover { box-shadow: var(--sh2); }
.item.on { box-shadow: 0 0 0 1px var(--brand) inset, var(--sh); }
.pin { position: absolute; top: 0; right: 0; font-size: 10.5px; padding: 1px 8px; border-radius: 0 13px 0 9px; background: var(--brand); color: #fff; }
.pin.coach { background: var(--steel); }
.h { display: flex; align-items: baseline; gap: 10px; padding-right: 42px; }
.h b { font-size: 13.5px; }
.h .tm { margin-left: auto; font-size: 11px; color: var(--t3); flex: none; }
.ex { font-size: 12.5px; color: var(--t2); margin: 5px 0 0; line-height: 1.7; }
.pager { display: flex; justify-content: center; margin-top: 4px; }
.detail { padding: 20px 22px; min-height: 420px; position: sticky; top: 0; }
.dh { display: flex; align-items: baseline; gap: 12px; }
.dh h3 { font-size: 17px; font-weight: 600; }
.dh .tm { margin-left: auto; font-size: 11.5px; color: var(--t3); flex: none; }
.divider { height: 1px; background: var(--line); margin: 12px 0 14px; }
.body { font-size: 13.5px; color: var(--t1); line-height: 1.95; }
.body :deep(p) { margin: 0 0 10px; }
.body :deep(li) { margin-left: 18px; }
</style>
