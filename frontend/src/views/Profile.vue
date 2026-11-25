<template>
  <div class="pf">
    <div class="card head">
      <el-upload class="up" :action="UPLOAD_URL" :show-file-list="false" :headers="headers"
                 :on-success="onAvatar" accept="image/*">
        <img class="big" :src="form.avatar || '/uploads/seed/avatar/08.jpg'" alt="头像">
        <span class="tip">点击更换头像</span>
      </el-upload>
      <div class="who">
        <h2>{{ form.realName }} <span class="chip">{{ roleName }}</span></h2>
        <div class="meta">
          <span>账号 {{ form.username }}</span>
          <span>手机 {{ form.phone || '-' }}</span>
          <span v-if="form.memberNo">会员号 {{ form.memberNo }}</span>
          <span v-if="form.lastLoginAt">上次登录 {{ $fmt(form.lastLoginAt) }}</span>
        </div>
      </div>
    </div>

    <div class="grid">
      <div class="card">
        <div class="card-h"><h2>基本资料</h2></div>
        <el-form :model="form" label-width="76px">
          <el-form-item label="姓名">
            <el-input v-model="form.realName" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="form.phone" />
          </el-form-item>
          <el-form-item label="角色">
            <el-input :model-value="roleName" disabled />
          </el-form-item>
          <el-button type="primary" :loading="saving" @click="save">保存资料</el-button>
        </el-form>
      </div>

      <div class="card">
        <div class="card-h"><h2>修改密码</h2></div>
        <el-form :model="pwd" label-width="76px">
          <el-form-item label="原密码">
            <el-input v-model="pwd.oldPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="新密码">
            <el-input v-model="pwd.newPassword" type="password" show-password placeholder="至少 6 位" />
          </el-form-item>
          <el-form-item label="确认">
            <el-input v-model="pwd.confirm" type="password" show-password />
          </el-form-item>
          <el-button type="primary" :loading="changing" @click="changePwd">更新密码</el-button>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { authApi, UPLOAD_URL } from '@/api'
import { ROLE_NAME, refreshProfile, userState } from '@/store/user'

const form = reactive({ realName: '', phone: '', avatar: '', username: '', memberNo: '', lastLoginAt: '' })
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const saving = ref(false)
const changing = ref(false)
const roleName = computed(() => ROLE_NAME[userState.user?.roleCode] || '')
const headers = computed(() => ({ Authorization: 'Bearer ' + localStorage.getItem('token') }))

onMounted(load)

async function load() {
  const d = await authApi.profile()
  Object.assign(form, {
    realName: d.realName, phone: d.phone, avatar: d.avatar, username: d.username,
    memberNo: d.memberNo || '', lastLoginAt: d.lastLoginAt
  })
}

function onAvatar(res) {
  if (res.code !== 200) return ElMessage.error(res.message || '上传失败')
  form.avatar = res.data.url
  ElMessage.success('头像已上传，保存后生效')
}

async function save() {
  saving.value = true
  try {
    await authApi.updateProfile({ realName: form.realName, phone: form.phone, avatar: form.avatar })
    await refreshProfile()
    ElMessage.success('资料已保存')
  } finally {
    saving.value = false
  }
}

async function changePwd() {
  if (!pwd.oldPassword || !pwd.newPassword) return ElMessage.warning('请填写原密码与新密码')
  if (pwd.newPassword.length < 6) return ElMessage.warning('新密码至少 6 位')
  if (pwd.newPassword !== pwd.confirm) return ElMessage.warning('两次输入的新密码不一致')
  changing.value = true
  try {
    await authApi.password({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    pwd.oldPassword = pwd.newPassword = pwd.confirm = ''
    ElMessage.success('密码已更新')
  } finally {
    changing.value = false
  }
}
</script>

<style scoped>
.pf { max-width: 900px; }
.head { display: flex; align-items: center; gap: 22px; margin-bottom: 14px; }
.up { text-align: center; cursor: pointer; }
.up .big { width: 82px; height: 82px; border-radius: 50%; object-fit: cover; display: block; border: 3px solid #fff; box-shadow: var(--sh); }
.up .tip { font-size: 11.5px; color: var(--t3); }
.who h2 { font-size: 20px; display: flex; align-items: center; gap: 8px; }
.meta { display: flex; gap: 18px; flex-wrap: wrap; color: var(--t3); font-size: 12.5px; margin-top: 4px; }
.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
:deep(.el-form-item) { margin-bottom: 14px; }
</style>
