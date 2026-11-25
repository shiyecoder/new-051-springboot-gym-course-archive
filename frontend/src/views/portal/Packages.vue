<template>
  <div class="wrap">
    <div class="sec-h">
      <h2>课包商城</h2><span class="sub">按节数计价，有效期内在系统里随时约教练</span>
      <div class="sp"></div>
      <router-link to="/portal/my-packages" class="more">我的课包<Icon name="arrow" :size="13" /></router-link>
    </div>

    <div class="grid">
      <div v-for="p in list" :key="p.id" class="pack">
        <img :src="p.cover" :alt="p.name">
        <div class="pb">
          <div class="ph">
            <b>{{ p.name }}</b>
            <span class="chip">{{ p.tags }}</span>
          </div>
          <p class="desc">{{ p.description }}</p>
          <div class="meta">
            <span>{{ p.totalSessions }} 节</span>
            <span>有效期 {{ p.validDays }} 天</span>
            <span>已售 {{ p.sold }}</span>
          </div>
          <div class="pf">
            <div class="price">¥{{ p.price }}<small>单节 ¥{{ p.unitPrice }}</small></div>
            <el-button type="primary" @click="openBuy(p)">立即购买</el-button>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="dlg" title="确认购买课包" width="480px">
      <div v-if="current" class="buy">
        <div class="row"><span class="muted">课包</span><b>{{ current.name }}</b></div>
        <div class="row"><span class="muted">节数 / 有效期</span><b>{{ current.totalSessions }} 节 / {{ current.validDays }} 天</b></div>
        <div class="row"><span class="muted">金额</span><b class="price-t">¥{{ current.price }}</b></div>
        <el-form label-width="70px" style="margin-top:10px">
          <el-form-item label="教练">
            <el-select v-model="coachId" style="width:100%" placeholder="选择带你的教练">
              <el-option v-for="c in coaches" :key="c.id" :label="`${c.name}（擅长 ${c.specialty}）`" :value="c.id" />
            </el-select>
          </el-form-item>
        </el-form>
        <el-alert title="购买后课时立即到账，可在「约课」里按教练档期预约" type="info" :closable="false" show-icon />
      </div>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="buy">确认购买</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon.vue'
import { packageApi, publicApi } from '@/api'

const router = useRouter()
const list = ref([])
const coaches = ref([])
const dlg = ref(false)
const saving = ref(false)
const current = ref(null)
const coachId = ref(null)

function openBuy(p) {
  current.value = p
  coachId.value = null
  dlg.value = true
}

async function buy() {
  if (!coachId.value) return ElMessage.warning('请选择教练')
  saving.value = true
  try {
    await packageApi.buy({ productId: current.value.id, coachId: coachId.value })
    dlg.value = false
    ElMessage.success('购买成功，课时已到账')
    await ElMessageBox.alert('课包已生成，去约第一节课？', '购买成功', { confirmButtonText: '去约课', type: 'success' })
    router.push('/portal/booking')
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  list.value = await publicApi.products()
  coaches.value = await publicApi.coaches()
})
</script>

<style scoped>
.grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 15px; }
.pack { background: #fff; border-radius: 14px; overflow: hidden; box-shadow: var(--sh); transition: .18s; }
.pack:hover { transform: translateY(-3px); box-shadow: var(--sh2); }
.pack img { width: 100%; aspect-ratio: 16/9; object-fit: cover; display: block; }
.pb { padding: 13px 15px 15px; }
.ph { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.ph b { font-size: 16px; }
.desc { color: var(--t2); font-size: 12.5px; margin: 6px 0 10px; min-height: 40px; }
.meta { display: flex; gap: 14px; font-size: 11.5px; color: var(--t3); }
.pf { display: flex; align-items: flex-end; justify-content: space-between; margin-top: 12px; }
.price { font-size: 22px; font-weight: 600; color: var(--brand); }
.price small { display: block; font-size: 11.5px; color: var(--t3); font-weight: 400; }
.buy .row { display: flex; justify-content: space-between; padding: 7px 0; border-bottom: 1px dashed var(--line); font-size: 13.5px; }
.price-t { color: var(--brand); font-size: 16px; }
.more { display: flex; align-items: center; gap: 2px; font-size: 12.5px; color: var(--t3); }
</style>
