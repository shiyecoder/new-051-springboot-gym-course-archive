import { createRouter, createWebHistory } from 'vue-router'
import { userState, homePath } from '@/store/user'

const MGR = ['manager']
const COACH = ['coach']
const BACK = ['manager', 'coach']
const MEMBER = ['member']

const routes = [
  { path: '/login', component: () => import('@/views/Login.vue'), meta: { public: true } },

  {
    path: '/',
    component: () => import('@/layouts/AdminLayout.vue'),
    redirect: () => homePath(),
    children: [
      // 店长
      { path: 'dashboard', component: () => import('@/views/admin/Dashboard.vue'), meta: { title: '运营看板', roles: MGR } },
      { path: 'members', component: () => import('@/views/admin/Members.vue'), meta: { title: '会员列表', roles: MGR } },
      { path: 'body-tests', component: () => import('@/views/admin/BodyTests.vue'), meta: { title: '体测记录', roles: MGR } },
      { path: 'package-products', component: () => import('@/views/admin/PackageProducts.vue'), meta: { title: '课包定价', roles: MGR } },
      { path: 'package-orders', component: () => import('@/views/admin/PackageOrders.vue'), meta: { title: '课包订单', roles: MGR } },
      { path: 'bookings', component: () => import('@/views/admin/Bookings.vue'), meta: { title: '约课记录', roles: MGR } },
      { path: 'schedules', component: () => import('@/views/admin/Schedules.vue'), meta: { title: '教练排期', roles: MGR } },
      { path: 'reviews', component: () => import('@/views/admin/Reviews.vue'), meta: { title: '课程评价', roles: MGR } },
      { path: 'plans', component: () => import('@/views/admin/Plans.vue'), meta: { title: '训练计划', roles: MGR } },
      { path: 'notices', component: () => import('@/views/admin/Notices.vue'), meta: { title: '公告管理', roles: MGR } },
      { path: 'users', component: () => import('@/views/admin/Users.vue'), meta: { title: '账号管理', roles: MGR } },
      { path: 'roles', component: () => import('@/views/admin/Roles.vue'), meta: { title: '角色管理', roles: MGR } },
      { path: 'menus', component: () => import('@/views/admin/Menus.vue'), meta: { title: '菜单管理', roles: MGR } },
      { path: 'logs', component: () => import('@/views/admin/Logs.vue'), meta: { title: '操作日志', roles: MGR } },

      // 私教
      { path: 'workbench', component: () => import('@/views/coach/Workbench.vue'), meta: { title: '今日工作台', roles: COACH } },
      { path: 'my-schedule', component: () => import('@/views/coach/MySchedule.vue'), meta: { title: '我的档期', roles: COACH } },
      { path: 'my-classes', component: () => import('@/views/coach/MyClasses.vue'), meta: { title: '我的课程', roles: COACH } },
      { path: 'my-members', component: () => import('@/views/coach/MyMembers.vue'), meta: { title: '我的会员', roles: COACH } },
      { path: 'my-plans', component: () => import('@/views/coach/MyPlans.vue'), meta: { title: '训练计划', roles: COACH } },

      // 个人中心（后台两种角色共用）
      { path: 'profile', component: () => import('@/views/Profile.vue'), meta: { title: '个人中心', roles: BACK } }
    ]
  },

  {
    path: '/portal',
    component: () => import('@/layouts/PortalLayout.vue'),
    redirect: '/portal/home',
    children: [
      { path: 'home', component: () => import('@/views/portal/Home.vue'), meta: { title: '首页', roles: MEMBER } },
      { path: 'coaches', component: () => import('@/views/portal/Coaches.vue'), meta: { title: '私教团队', roles: MEMBER } },
      { path: 'packages', component: () => import('@/views/portal/Packages.vue'), meta: { title: '课包商城', roles: MEMBER } },
      { path: 'my-packages', component: () => import('@/views/portal/MyPackages.vue'), meta: { title: '我的课包', roles: MEMBER } },
      { path: 'booking', component: () => import('@/views/portal/Booking.vue'), meta: { title: '约课', roles: MEMBER } },
      { path: 'my-bookings', component: () => import('@/views/portal/MyBookings.vue'), meta: { title: '我的课程', roles: MEMBER } },
      { path: 'body', component: () => import('@/views/portal/BodyTrend.vue'), meta: { title: '体测档案', roles: MEMBER } },
      { path: 'plans', component: () => import('@/views/portal/Plans.vue'), meta: { title: '训练计划', roles: MEMBER } },
      { path: 'reviews', component: () => import('@/views/portal/Reviews.vue'), meta: { title: '我的评价', roles: MEMBER } },
      { path: 'notices', component: () => import('@/views/portal/Notices.vue'), meta: { title: '健身公告', roles: MEMBER } },
      { path: 'profile', component: () => import('@/views/Profile.vue'), meta: { title: '个人中心', roles: MEMBER } }
    ]
  },

  { path: '/:pathMatch(.*)*', redirect: () => homePath() }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const token = localStorage.getItem('token')
  if (to.meta.public) return true
  if (!token) return { path: '/login', query: { redirect: to.fullPath } }
  const role = userState.user?.roleCode
  if (to.meta.roles && role && !to.meta.roles.includes(role)) return { path: homePath() }
  return true
})

export default router
