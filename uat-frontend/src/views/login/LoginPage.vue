<template>
  <div class="login-shell">
    <div class="login-panel">
      <div>
        <p class="eyebrow">UAT Platform</p>
        <h1>登录并进入交付闭环</h1>
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" @submit.prevent="handleLogin">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="密码" />
        </el-form-item>
        <el-button type="primary" native-type="submit" :loading="loading" style="width:100%">
          登录
        </el-button>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { login } from '@/api/auth'

const router = useRouter()
const authStore = useAuthStore()
const formRef = ref()
const loading = ref(false)
const form = reactive({ username: 'admin', password: 'admin123' })
const rules = {
  username: [{ required: true, message: '请输入用户名' }],
  password: [{ required: true, message: '请输入密码' }]
}

async function handleLogin() {
  await formRef.value.validate()
  loading.value = true
  try {
    const res = await login(form)
    authStore.setAuth(res.data)
    router.push('/')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-shell {
  min-height: 100vh;
  display: grid;
  place-items: center;
  background:
    radial-gradient(circle at top left, rgba(217, 119, 6, 0.28), transparent 30%),
    radial-gradient(circle at bottom right, rgba(22, 163, 74, 0.18), transparent 35%),
    linear-gradient(135deg, #f8f5ef 0%, #f1ebdd 100%);
}
.login-panel {
  width: min(420px, calc(100vw - 32px));
  padding: 32px;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 20px 60px rgba(60, 41, 14, 0.12);
}
.eyebrow {
  margin: 0 0 8px;
  color: #92400e;
  text-transform: uppercase;
  letter-spacing: 0.12em;
  font-size: 12px;
}
h1 {
  margin: 0 0 24px;
  font-size: 28px;
  color: #1f2937;
}
</style>
