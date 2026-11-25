<template>
  <div class="wrap">
    <div class="sec-h">
      <h2>我的课包</h2><span class="sub">课时、有效期与续课建议</span>
      <div class="sp"></div>
      <router-link to="/portal/packages" class="more">买新课包<Icon name="arrow" :size="13" /></router-link>
    </div>

    <div class="grid">
      <div v-for="p in list" :key="p.id" class="card pk" :class="{ dim: p.status !== 1 }">
        <div class="ph">
          <img :src="p.cover" alt="">
          <div class="pi">
            <b>{{ p.productName }}</b>
            <small>{{ p.packageNo }} · 教练 {{ p.coachName }}</small>
            <span class="chip" :class="{ o: p.status === 2, s: p.status === 3 }">{{ { 1: '有效', 2: '用完', 3: '过期' }[p.status] }}</span>
          </div>
        </div>
        <div class="prog">
          <div class="pn"><b>{{ p.remainSessions }}</b><span>/ {{ p.totalSessions }} 节剩余</span></div>
          <div class="bar"><i :style="{ width: pct(p.usedSessions, p.totalSessions) + '%' }"></i></div>
          <div class="pr2">已上 {{ p.usedSessions }} 节 · 有效期至 {{ $fmtDate(p.expireDate) }}
            <span v-if="p.expiring" class="st-warn">（{{ p.daysLeft }} 天后到期）</span>
          </div>
        </div>
        <div class="acts">
          <el-button type="primary" size="small" @click="$router.push('/portal/booking')">去约课</el-button>
          <el-button size="small" @click="openRenew(p)">续费续课</el-button>
        </div>
      </div>
    </div>
    <div v-if="!list.length" class="card empty">还没有课包，先去<a class="lnk" @click="$router.push('/portal/packages')">课包商城</a>挑一个</div>

    <el-dialog v-model="dlg" title="续费续课" width="460px">
      <p class="muted" v-if="current">当前课包 {{ current.packageNo }}：{{ current.remainSessions }} 节剩余，到期 {{ $fmtDate(current.expireDate) }}</p>
      <el-form label-width="88px">
        <el-form-item label="续费课包">
          <el-select v-model="productId" style="width:100%">
            <el-option v-for="p in products" :key="p.id" :label="`${p.name} · ${p.totalSessions} 节 · ¥${p.price}`" :value="p.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <el-alert title="续费后课时累加、有效期顺延；到店或微信确认付款即可" type="info" :closable="false" show-icon />
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="renew">确认续费</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon.vue'
import { packageApi, publicApi } from '@/api'
import { pct } from '@/utils/format'

const list = ref([])
const products = ref([])
const dlg = ref(false)
const saving = ref(false)
const current = ref(null)
const productId = ref(null)

async function load() {
  list.value = await packageApi.mine()
}

function openRenew(p) {
  current.value = p
  productId.value = p.productId
  dlg.value = true
}

async function renew() {
  saving.value = true
  try {
    await packageApi.renew(current.value.id, { productId: productId.value })
    ElMessage.success('已续费，课时与有效期已顺延')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  products.value = await publicApi.products()
  load()
})
</script>

<style scoped>
.grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 14px; }
.pk { padding: 14px 16px; }
.pk.dim { opacity: .78; }
.ph { display: flex; gap: 12px; }
.ph img { width: 78px; height: 60px; border-radius: 9px; object-fit: cover; }
.pi b { font-size: 15px; display: block; }
.pi small { color: var(--t3); font-size: 11.5px; display: block; margin: 2px 0 5px; }
.prog { margin: 14px 0 12px; }
.pn b { font-size: 24px; color: var(--brand); }
.pn span { font-size: 12px; color: var(--t3); margin-left: 5px; }
.bar { margin: 6px 0; }
.pr2 { font-size: 11.5px; color: var(--t3); }
.acts { display: flex; gap: 8px; }
.lnk { color: var(--brand); cursor: pointer; margin: 0 3px; }
.more { display: flex; align-items: center; gap: 2px; font-size: 12.5px; color: var(--t3); }
</style>
