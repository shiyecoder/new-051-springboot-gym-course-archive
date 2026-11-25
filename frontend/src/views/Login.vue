<template>
  <div class="login">
    <!-- 左侧：场馆实景 + 品牌叙事 -->
    <section class="art">
      <!-- 背景图放前端 public/brand，后端未启动时也不掉图 -->
      <img class="bg" :src="'/brand/login-bg.jpg'" alt="砺行健身私教区">
      <div class="mask"></div>
      <div class="art-in">
        <div class="brand">
          <span class="mark"><Icon name="dumbbell" :size="20" /></span>
          <div>
            <b>砺行健身</b>
            <small>LI XING FITNESS · 私教与体测档案</small>
          </div>
        </div>

        <h1>每一节课<br>都留下数字</h1>
        <p class="sub">体测、课包、约课、训练计划串成一条线，教练按数据改方案，会员看得见自己的变化。</p>

        <ul class="feats">
          <li>
            <span class="ic"><Icon name="trend" :size="16" /></span>
            <div><b>体测有对比</b><small>体重、体脂、围度、动作评估四项，每 4 周复测自动出折线</small></div>
          </li>
          <li>
            <span class="ic"><Icon name="calendar" :size="16" /></span>
            <div><b>约课看档期</b><small>按教练空闲时段约，同一时段只排一名会员</small></div>
          </li>
          <li>
            <span class="ic"><Icon name="clipboard" :size="16" /></span>
            <div><b>课时不糊涂</b><small>每节课消课扣 1 节，剩余节数与有效期随时可查</small></div>
          </li>
        </ul>

        <div class="quote">
          <Icon name="target" :size="15" />
          <span>练得对不对，看数据；练得下去吗，看计划。</span>
        </div>
      </div>
    </section>

    <!-- 右侧：登录 / 注册 -->
    <section class="panel">
      <div class="box">
        <div class="tabs">
          <button :class="{ on: mode === 'login' }" @click="mode = 'login'">登录</button>
          <button :class="{ on: mode === 'register' }" @click="mode = 'register'">会员注册</button>
        </div>

        <template v-if="mode === 'login'">
          <h2>回到训练场</h2>
          <p class="tip">店长、私教与会员共用同一入口</p>
          <el-form :model="form" @submit.prevent>
            <el-form-item>
              <el-input v-model="form.username" size="large" placeholder="登录账号 / 手机号" :prefix-icon="User" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="form.password" type="password" size="large" placeholder="登录密码"
                        :prefix-icon="Lock" show-password @keyup.enter="doLogin" />
            </el-form-item>
            <el-button type="primary" size="large" class="submit" :loading="loading" @click="doLogin">
              进入训练场
            </el-button>
          </el-form>

          <div class="demo">
            <div class="dh">演示账号（密码均为 123456，admin 为 admin123）</div>
            <div class="chips">
              <span class="chip-d" @click="fill('admin', 'admin123')">店长 admin</span>
              <span class="chip-d" @click="fill('coach01', '123456')">私教 coach01</span>
              <span class="chip-d" @click="fill('member01', '123456')">会员 member01</span>
            </div>
          </div>
        </template>

        <template v-else>
          <h2>成为砺行会员</h2>
          <p class="tip">注册后可购买课包、预约私教、查看体测对比</p>
          <el-form :model="reg" label-position="top">
            <el-form-item label="登录账号">
              <el-input v-model="reg.username" size="large" placeholder="至少 4 位，建议用手机号" />
            </el-form-item>
            <el-form-item label="真实姓名">
              <el-input v-model="reg.realName" size="large" placeholder="体测档案与课程记录会用这个名字" />
            </el-form-item>
            <el-form-item label="手机号">
              <el-input v-model="reg.phone" size="large" placeholder="11 位手机号，用于建档与联系" />
            </el-form-item>
            <el-form-item label="密码">
              <el-input v-model="reg.password" type="password" size="large" placeholder="至少 6 位" show-password />
            </el-form-item>
            <el-button type="primary" size="large" class="submit" :loading="loading" @click="doRegister">
              注册并登录
            </el-button>
          </el-form>
        </template>

        <div class="foot">© 2026 砺行健身 · 健身房私教课程与体测档案系统</div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import Icon from '@/components/Icon.vue'
import { authApi } from '@/api'
import { setSession, homePath } from '@/store/user'

const router = useRouter()
const route = useRoute()
const mode = ref('login')
const loading = ref(false)
const form = reactive({ username: 'admin', password: 'admin123' })
const reg = reactive({ username: '', realName: '', phone: '', password: '' })

function fill(u, p) {
  form.username = u
  form.password = p
}

async function doLogin() {
  if (!form.username || !form.password) return ElMessage.warning('请填写账号与密码')
  loading.value = true
  try {
    const d = await authApi.login({ username: form.username.trim(), password: form.password })
    setSession(d)
    ElMessage.success(`欢迎回来，${d.userInfo.realName}`)
    router.replace(route.query.redirect || homePath())
  } catch (e) {
    /* 错误提示由请求拦截器统一弹出 */
  } finally {
    loading.value = false
  }
}

async function doRegister() {
  if (!reg.username || !reg.phone || !reg.password) return ElMessage.warning('请填写账号、手机号与密码')
  loading.value = true
  try {
    const d = await authApi.register({ ...reg })
    setSession(d)
    ElMessage.success('注册成功，已为你登录')
    router.replace('/portal/home')
  } catch (e) {
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login { min-height: 100vh; display: grid; grid-template-columns: 1.15fr .85fr; background: #14171B; }
/* ---- 左图 ---- */
.art { position: relative; overflow: hidden; display: flex; align-items: flex-end; }
.art .bg { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; }
.art .mask { position: absolute; inset: 0; background: linear-gradient(180deg, rgba(18, 21, 25, .34) 0%, rgba(14, 16, 19, .80) 52%, rgba(10, 12, 14, .96) 100%); }
.art-in { position: relative; padding: 50px 54px 52px; color: #fff; max-width: 620px; }
.brand { display: flex; align-items: center; gap: 12px; margin-bottom: 40px; }
.brand .mark { width: 40px; height: 40px; border-radius: 12px; background: var(--brand); display: grid; place-items: center; }
.brand b { font-size: 17px; letter-spacing: 1px; display: block; }
.brand small { font-size: 10.5px; letter-spacing: 1.4px; color: rgba(255, 255, 255, .58); }
.art-in h1 { font-size: 40px; line-height: 1.26; font-weight: 600; letter-spacing: 1px; }
.art-in .sub { margin: 16px 0 30px; color: rgba(255, 255, 255, .72); font-size: 14px; letter-spacing: .3px; }
.feats { list-style: none; padding: 0; margin: 0; display: flex; flex-direction: column; gap: 15px; }
.feats li { display: flex; gap: 12px; align-items: flex-start; }
.feats .ic { width: 34px; height: 34px; border-radius: 10px; flex: none; background: rgba(255, 255, 255, .1); border: 1px solid rgba(255, 255, 255, .16); display: grid; place-items: center; color: #F3C9BD; }
.feats b { font-size: 14px; font-weight: 500; display: block; }
.feats small { color: rgba(255, 255, 255, .6); font-size: 12.5px; }
.quote { margin-top: 38px; display: inline-flex; align-items: center; gap: 8px; font-size: 12.5px; color: rgba(255, 255, 255, .55); border-left: 2px solid rgba(200, 69, 47, .9); padding-left: 10px; }

/* ---- 右侧表单 ---- */
.panel { background: radial-gradient(120% 90% at 100% 0%, #F4F1EC 0%, #FBFAF7 46%, #F6F3EE 100%); display: flex; align-items: center; justify-content: center; padding: 40px; position: relative; overflow: hidden; }
.panel::before { content: ''; position: absolute; width: 460px; height: 460px; border-radius: 50%; left: -180px; bottom: -200px; background: radial-gradient(circle, rgba(200, 69, 47, .12), rgba(200, 69, 47, 0) 68%); }
.panel::after { content: ''; position: absolute; width: 260px; height: 260px; border-radius: 50%; right: -90px; top: -80px; background: radial-gradient(circle, rgba(224, 162, 74, .12), rgba(224, 162, 74, 0) 70%); }
.box { width: 100%; max-width: 372px; position: relative; z-index: 1; }
.tabs { display: flex; gap: 6px; background: #EDE9E3; padding: 4px; border-radius: 12px; margin-bottom: 24px; }
.tabs button { flex: 1; border: 0; background: transparent; padding: 9px 0; border-radius: 9px; font-size: 13.5px; color: var(--t2); cursor: pointer; font-family: inherit; }
.tabs button.on { background: #fff; color: var(--brand-d); font-weight: 600; box-shadow: 0 1px 4px rgba(35, 38, 43, .1); }
.box h2 { font-size: 23px; font-weight: 600; letter-spacing: .5px; }
.box .tip { color: var(--t3); font-size: 12.5px; margin: 6px 0 20px; }
.submit { width: 100%; margin-top: 6px; height: 44px; font-size: 15px; letter-spacing: 2px; }
.demo { margin-top: 22px; padding-top: 16px; border-top: 1px dashed var(--line); }
.demo .dh { font-size: 12px; color: var(--t3); margin-bottom: 9px; }
.chips { display: flex; flex-wrap: wrap; gap: 7px; }
.chip-d { font-size: 12px; padding: 5px 10px; border-radius: 8px; cursor: pointer; background: var(--brand-l); color: var(--brand-d); border: 1px solid #F0D2C9; }
.chip-d:hover { background: #F7DDD5; }
.foot { margin-top: 26px; font-size: 11.5px; color: var(--t3); text-align: center; }
:deep(.el-form-item) { margin-bottom: 15px; }
:deep(.el-form-item__label) { font-size: 12.5px; color: var(--t2); padding-bottom: 4px; }
</style>
