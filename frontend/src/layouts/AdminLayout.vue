<template>
  <div class="shell" :class="'skin-' + role">
    <aside class="side">
      <div class="brand">
        <div class="logo"><Icon name="dumbbell" :size="19" /></div>
        <div class="bt">
          <b>{{ brand }}</b>
          <small>{{ subBrand }}</small>
        </div>
      </div>

      <nav class="nav">
        <template v-for="m in menuTree" :key="m.id">
          <div v-if="m.children && m.children.length" class="grp">{{ m.name }}</div>
          <router-link v-if="!m.children || !m.children.length" :to="m.path || '/'" class="item"
                       :class="{ on: isOn(m.path) }">
            <Icon :name="iconOf(m)" :size="17" /><span>{{ m.name }}</span>
            <i v-if="badgeOf(m.path) > 0" class="badge">{{ badgeOf(m.path) }}</i>
          </router-link>
          <router-link v-for="c in (m.children || [])" :key="c.id" :to="c.path || '/'" class="item"
                       :class="{ on: isOn(c.path) }">
            <Icon :name="iconOf(c)" :size="17" /><span>{{ c.name }}</span>
            <i v-if="badgeOf(c.path) > 0" class="badge">{{ badgeOf(c.path) }}</i>
          </router-link>
        </template>
      </nav>

      <div class="me">
        <img :src="user.avatar || '/uploads/seed/avatar/02.jpg'" alt="头像">
        <div class="who">
          <b>{{ user.realName }}</b>
          <small>{{ roleName }}</small>
        </div>
        <el-dropdown trigger="click" @command="onCommand">
          <span class="more"><Icon name="menu" :size="16" /></span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人中心</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </aside>

    <div class="main">
      <header class="top">
        <h1>{{ pageTitle }}</h1>
        <span class="crumb">/ {{ roleName }}工作台</span>
        <div class="sp"></div>
        <div class="pill" v-if="todoText" @click="goTodo">
          <Icon name="bell" :size="15" />
          <span>{{ todoText }}</span>
        </div>
        <div class="today">{{ todayText }}</div>
      </header>
      <div class="content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from '@/components/Icon.vue'
import { userState, roleName, clearSession } from '@/store/user'
import { statApi } from '@/api'

const route = useRoute()
const router = useRouter()
const user = computed(() => userState.user || {})
const role = computed(() => user.value.roleCode || 'manager')
const pending = ref({})
// 待办统计没回来之前不渲染右上角胶囊，否则会先闪一句「今日 0 节课 · 0 人待上课」
const statLoaded = ref(false)

const brand = computed(() => (role.value === 'coach' ? '砺行 · 私教工作台' : '砺行健身'))
const subBrand = computed(() => (role.value === 'coach' ? '档期 · 上课 · 计划' : '私教 · 体测 · 业绩'))

// 侧边栏按角色从 /api/menu/routes 取（登录时已带回），菜单管理自身 visible=0 不会出现
const menuTree = computed(() => userState.menus || [])

const pageTitle = computed(() => route.meta.title || '')
const todayText = computed(() => {
  const d = new Date()
  const w = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()]
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')} ${w}`
})

const todoText = computed(() => {
  if (!statLoaded.value) return ''
  const p = pending.value
  if (role.value === 'coach') {
    return `今日 ${p.todayClasses || 0} 节课 · ${p.pendingFinish || 0} 人待消课`
  }
  const parts = []
  if (p.todayClasses) parts.push(`今日 ${p.todayClasses} 节课`)
  if (p.expiring) parts.push(`${p.expiring} 个课包临近到期`)
  if (p.pendingPlan) parts.push(`${p.pendingPlan} 份计划在周期中`)
  return parts.length ? parts.join(' · ') : '暂无待办'
})

/** 菜单表存的是图标标识，这里做一次对齐（缺省回落 dashboard） */
const ICON_ALIAS = {
  DataLine: 'dashboard', House: 'home', Calendar: 'calendar', Box: 'box', Tickets: 'clipboard',
  Clock: 'clock', Goods: 'wallet', Grid: 'grid', Star: 'star', Bell: 'bell', User: 'user',
  Avatar: 'user', Menu: 'menu', Document: 'document', Setting: 'setting', TrendCharts: 'trend',
  UserFilled: 'users'
}
function iconOf(m) {
  return ICON_ALIAS[m.icon] || m.icon || 'dashboard'
}

/** 侧边栏角标：待消课 / 临近到期 / 进行中计划 */
function badgeOf(path) {
  if (path === '/bookings' || path === '/my-classes') return pending.value.pendingFinish || 0
  if (path === '/package-orders') return pending.value.expiring || 0
  if (path === '/plans' || path === '/my-plans') return pending.value.pendingPlan || 0
  return 0
}

function isOn(path) {
  if (!path || path === '#') return false
  return route.path === path || route.path.startsWith(path + '/')
}

function goTodo() {
  if (role.value === 'coach') router.push('/my-classes')
  else if (pending.value.expiring) router.push('/package-orders')
  else router.push('/bookings')
}

function onCommand(c) {
  if (c === 'profile') router.push('/profile')
  if (c === 'logout') {
    clearSession()
    router.push('/login')
  }
}

onMounted(async () => {
  try {
    pending.value = (await statApi.workbench()) || {}
  } catch (e) { pending.value = {} }
  statLoaded.value = true
})
</script>

<style scoped>
.shell { display: grid; grid-template-columns: 220px 1fr; min-height: 100vh; }
.side {
  background: linear-gradient(180deg, #23272E, #171A1F);
  color: #E8E9EB; padding: 18px 0; display: flex; flex-direction: column;
  position: sticky; top: 0; height: 100vh;
}
/* 私教：暖钢色皮肤，与店长的黑色 + 砖红明显区分 */
.skin-coach .side { background: linear-gradient(180deg, #3A3229, #241F19); }
.brand { display: flex; align-items: center; gap: 10px; padding: 0 18px 16px; border-bottom: 1px solid rgba(255, 255, 255, .1); }
.brand .logo { width: 34px; height: 34px; border-radius: 10px; background: var(--brand); display: grid; place-items: center; color: #fff; flex: none; }
.skin-coach .brand .logo { background: #C08A3E; }
.brand .bt { min-width: 0; }
.brand b { font-size: 14px; letter-spacing: .3px; display: block; white-space: nowrap; }
.brand small { display: block; font-size: 10.5px; color: #9AA0A8; }
.skin-coach .brand small { color: #BDAE97; }
.nav { padding: 10px; display: flex; flex-direction: column; gap: 1px; overflow: auto; flex: 1; min-height: 0; }
.nav .grp { font-size: 10.5px; letter-spacing: 1px; color: #7E858E; padding: 12px 12px 5px; }
.skin-coach .nav .grp { color: #A79781; }
.item { display: flex; align-items: center; gap: 10px; padding: 9px 12px; border-radius: 9px; color: #C3C7CE; font-size: 13.5px; }
.item:hover { background: rgba(255, 255, 255, .07); color: #fff; }
.item.on { background: var(--brand); color: #fff; font-weight: 500; }
.skin-coach .item.on { background: #A9762F; }
.item .badge { margin-left: auto; background: rgba(255, 255, 255, .22); color: #fff; font-size: 11px; font-style: normal; padding: 0 6px; border-radius: 99px; line-height: 16px; }
.me { margin-top: auto; padding: 13px 14px 6px; border-top: 1px solid rgba(255, 255, 255, .1); display: flex; align-items: center; gap: 10px; }
.me img { width: 32px; height: 32px; border-radius: 50%; object-fit: cover; }
.me .who { flex: 1; min-width: 0; font-size: 13px; color: #D5D8DD; }
.me .who b { display: block; font-weight: 500; }
.me .who small { color: #9AA0A8; font-size: 11px; }
.skin-coach .me .who small { color: #BDAE97; }
.more { color: #C3C7CE; cursor: pointer; display: grid; place-items: center; width: 26px; height: 26px; border-radius: 6px; }
.more:hover { background: rgba(255, 255, 255, .1); }
.main { min-width: 0; display: flex; flex-direction: column; }
.top { height: 58px; background: #fff; border-bottom: 1px solid var(--line); display: flex; align-items: center; gap: 12px; padding: 0 20px; position: sticky; top: 0; z-index: 5; }
.top h1 { font-size: 16.5px; font-weight: 600; }
.top .crumb { color: var(--t3); font-size: 12.5px; }
.top .sp { flex: 1; }
.top .today { font-size: 12.5px; color: var(--t3); }
.pill { display: flex; align-items: center; gap: 6px; font-size: 12.5px; color: var(--brand); background: var(--brand-l); border-radius: 99px; padding: 4px 11px; cursor: pointer; }
.pill:hover { background: #F7DFD8; }
.skin-coach .pill { color: #A9762F; background: var(--accent-l); }
.content { padding: 14px 16px 18px; flex: 1; background: var(--bg); }
.fade-enter-active, .fade-leave-active { transition: opacity .18s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
</style>
