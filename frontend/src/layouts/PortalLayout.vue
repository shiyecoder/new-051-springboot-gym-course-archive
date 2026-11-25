<template>
  <div class="portal">
    <header class="pnav">
      <router-link to="/portal/home" class="lg">
        <span><Icon name="dumbbell" :size="17" /></span>砺行健身
      </router-link>
      <nav class="lk">
        <router-link to="/portal/home" :class="{ on: route.path === '/portal/home' }">首页</router-link>
        <router-link to="/portal/coaches" :class="{ on: route.path === '/portal/coaches' }">私教团队</router-link>
        <router-link to="/portal/packages" :class="{ on: route.path === '/portal/packages' }">课包商城</router-link>
        <router-link to="/portal/booking" :class="{ on: route.path === '/portal/booking' }">约课</router-link>
        <router-link to="/portal/body" :class="{ on: route.path === '/portal/body' }">体测档案</router-link>
        <router-link to="/portal/notices" :class="{ on: route.path === '/portal/notices' }">公告</router-link>
      </nav>
      <div class="sp"></div>
      <div class="me">
        <router-link to="/portal/my-packages" class="lnk">我的课包<i v-if="remain > 0" class="dot-badge">{{ remain }}</i></router-link>
        <router-link to="/portal/my-bookings" class="lnk">我的课程</router-link>
        <router-link to="/portal/plans" class="lnk">训练计划</router-link>
        <el-dropdown trigger="click" @command="onCommand">
          <span class="who">
            <img :src="user.avatar || '/uploads/seed/avatar/08.jpg'" alt="头像">
            <span>{{ user.realName }}</span>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人中心</el-dropdown-item>
              <el-dropdown-item command="reviews">我的评价</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>

    <main class="body">
      <router-view v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>

    <footer class="foot">
      <div class="wrapf">
        <div>
          <b>砺行健身</b>
          <div class="muted">私教一对一定制 · 每 4 周复测 · 数据看得见</div>
        </div>
        <div class="muted">© 2026 砺行健身 · 私教课程与体测档案系统</div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from '@/components/Icon.vue'
import { userState, clearSession } from '@/store/user'
import { statApi } from '@/api'

const route = useRoute()
const router = useRouter()
const user = computed(() => userState.user || {})
const remain = ref(0)

function onCommand(c) {
  if (c === 'profile') router.push('/portal/profile')
  if (c === 'reviews') router.push('/portal/reviews')
  if (c === 'logout') {
    clearSession()
    router.push('/login')
  }
}

onMounted(async () => {
  try {
    const w = await statApi.workbench()
    remain.value = w.remainSessions || 0
  } catch (e) { remain.value = 0 }
})
</script>

<style scoped>
.portal { min-height: 100vh; display: flex; flex-direction: column; background: var(--bg); }
.pnav { height: 62px; background: #fff; border-bottom: 1px solid var(--line); display: flex; align-items: center; padding: 0 32px; gap: 26px; position: sticky; top: 0; z-index: 20; }
.pnav .lg { display: flex; align-items: center; gap: 9px; font-weight: 600; font-size: 16px; letter-spacing: .4px; }
.pnav .lg span { width: 31px; height: 31px; border-radius: 9px; background: var(--brand); color: #fff; display: grid; place-items: center; }
.pnav .lk { display: flex; gap: 20px; font-size: 13.5px; color: var(--t2); }
.pnav .lk a { padding: 4px 0; border-bottom: 2px solid transparent; }
.pnav .lk a.on { color: var(--brand); font-weight: 600; border-bottom-color: var(--brand); }
.pnav .sp { flex: 1; }
.pnav .me { display: flex; align-items: center; gap: 15px; font-size: 13px; color: var(--t2); }
.lnk { position: relative; }
.lnk:hover { color: var(--brand); }
.dot-badge { font-style: normal; background: var(--brand); color: #fff; font-size: 10.5px; border-radius: 99px; padding: 0 5px; margin-left: 3px; line-height: 15px; display: inline-block; }
.who { display: flex; align-items: center; gap: 7px; cursor: pointer; color: var(--t1); font-size: 13px; }
.who img { width: 30px; height: 30px; border-radius: 50%; object-fit: cover; }
.body { flex: 1; }
.foot { background: #22262B; color: #D6D9DD; padding: 20px 0; margin-top: 20px; }
.wrapf { max-width: 1180px; margin: 0 auto; display: flex; justify-content: space-between; align-items: center; font-size: 12.5px; }
.wrapf b { font-size: 14px; }
.fade-enter-active, .fade-leave-active { transition: opacity .18s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
</style>
