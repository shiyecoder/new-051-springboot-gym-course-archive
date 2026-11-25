import http from './request'

/** 认证 */
export const authApi = {
  login: data => http.post('/auth/login', data),
  register: data => http.post('/auth/register', data),
  logout: () => http.post('/auth/logout'),
  profile: () => http.get('/auth/profile'),
  updateProfile: data => http.put('/auth/profile', data),
  password: data => http.put('/auth/password', data)
}

/** 字典 */
export const dictApi = {
  all: () => http.get('/dict/all'),
  one: t => http.get('/dict/' + t)
}

/** 会员档案 */
export const memberApi = {
  page: p => http.get('/member/page', { params: p }),
  options: () => http.get('/member/options'),
  mine: () => http.get('/member/mine'),
  detail: id => http.get('/member/' + id),
  add: d => http.post('/member', d),
  update: (id, d) => http.put('/member/' + id, d),
  remove: id => http.delete('/member/' + id)
}

/** 体测 */
export const bodyTestApi = {
  page: p => http.get('/body-test/page', { params: p }),
  add: d => http.post('/body-test', d),
  remove: id => http.delete('/body-test/' + id),
  trend: (memberId, months) => http.get('/body-test/trend', { params: { memberId, months } }),
  latest: memberId => http.get('/body-test/latest/' + memberId)
}

/** 课包产品 */
export const productApi = {
  page: p => http.get('/package-product/page', { params: p }),
  list: onlyOnSale => http.get('/package-product/list', { params: { onlyOnSale } }),
  add: d => http.post('/package-product', d),
  update: (id, d) => http.put('/package-product/' + id, d),
  remove: id => http.delete('/package-product/' + id)
}

/** 课时账户 */
export const packageApi = {
  page: p => http.get('/package/page', { params: p }),
  mine: () => http.get('/package/mine'),
  buy: d => http.post('/package', d),
  renew: (id, d) => http.put(`/package/${id}/renew`, d),
  reminders: memberId => http.get('/package/reminders', { params: { memberId } }),
  remove: id => http.delete('/package/' + id)
}

/** 约课 */
export const bookingApi = {
  page: p => http.get('/booking/page', { params: p }),
  mine: () => http.get('/booking/mine'),
  today: () => http.get('/booking/today'),
  slots: coachId => http.get('/booking/slots', { params: { coachId } }),
  create: d => http.post('/booking', d),
  cancel: (id, d) => http.put(`/booking/${id}/cancel`, d || {}),
  finish: (id, d) => http.put(`/booking/${id}/finish`, d || {})
}

/** 档期 */
export const scheduleApi = {
  page: p => http.get('/schedule/page', { params: p }),
  week: (coachId, startDate, days = 7) => http.get('/schedule/week', { params: { coachId, startDate, days } }),
  available: coachId => http.get('/schedule/available', { params: { coachId } }),
  batch: d => http.post('/schedule/batch', d),
  add: d => http.post('/schedule', d),
  update: (id, d) => http.put('/schedule/' + id, d),
  remove: id => http.delete('/schedule/' + id)
}

/** 训练计划 */
export const planApi = {
  page: p => http.get('/plan/page', { params: p }),
  mine: () => http.get('/plan/mine'),
  detail: id => http.get('/plan/' + id),
  add: d => http.post('/plan', d),
  update: (id, d) => http.put('/plan/' + id, d),
  execute: (id, d) => http.post(`/plan/${id}/execute`, d),
  remove: id => http.delete('/plan/' + id)
}

/** 评价 */
export const reviewApi = {
  page: p => http.get('/review/page', { params: p }),
  mine: () => http.get('/review/mine'),
  summary: () => http.get('/review/summary'),
  add: d => http.post('/review', d),
  reply: (id, d) => http.put(`/review/${id}/reply`, d)
}

/** 公告 */
export const noticeApi = {
  list: p => http.get('/notice/list', { params: p }),
  latest: (role, limit = 5) => http.get('/notice/latest', { params: { role, limit } }),
  detail: id => http.get('/notice/' + id),
  add: d => http.post('/notice', d),
  update: (id, d) => http.put('/notice/' + id, d),
  remove: id => http.delete('/notice/' + id)
}

/** 账号 / 角色 / 菜单 / 日志 */
export const userApi = {
  list: p => http.get('/user/list', { params: p }),
  coaches: () => http.get('/user/coaches'),
  add: d => http.post('/user', d),
  update: (id, d) => http.put('/user/' + id, d),
  reset: id => http.put(`/user/${id}/reset-password`),
  remove: id => http.delete('/user/' + id)
}

export const roleApi = {
  list: () => http.get('/role/list'),
  add: d => http.post('/role', d),
  update: (id, d) => http.put('/role/' + id, d),
  remove: id => http.delete('/role/' + id),
  menus: id => http.get(`/role/${id}/menus`),
  assign: (id, d) => http.put(`/role/${id}/menus`, d),
  menuTree: () => http.get('/role/menu-tree')
}

export const menuApi = {
  routes: () => http.get('/menu/routes'),
  tree: () => http.get('/menu/tree'),
  add: d => http.post('/menu', d),
  update: (id, d) => http.put('/menu/' + id, d),
  remove: id => http.delete('/menu/' + id)
}

export const logApi = {
  list: p => http.get('/log/list', { params: p })
}

/** 统计 */
export const statApi = {
  dashboard: () => http.get('/stat/dashboard'),
  workbench: () => http.get('/stat/workbench'),
  memberHome: () => http.get('/stat/member-home')
}

/** 门户公开数据 */
export const publicApi = {
  home: () => http.get('/public/home'),
  coaches: () => http.get('/public/coaches'),
  coach: id => http.get('/public/coach/' + id),
  products: () => http.get('/public/products'),
  reviews: (coachId, limit = 6) => http.get('/public/reviews', { params: { coachId, limit } }),
  notices: p => http.get('/public/notices', { params: p }),
  notice: id => http.get('/public/notice/' + id)
}

/** 文件上传地址（供 el-upload 用） */
export const UPLOAD_URL = '/api/file/upload'
