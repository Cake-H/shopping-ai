<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-header">
        <h1>购物智析平台</h1>
        <p>智能电商 · Text2SQL · 数据分析</p>
      </div>
      <el-tabs v-model="tab">
        <el-tab-pane label="登录" name="login">
          <el-form :model="loginForm" :rules="rules" ref="loginRef" @submit.prevent="onLogin">
            <el-form-item prop="username">
              <el-input v-model="loginForm.username" placeholder="账号" prefix-icon="User" size="large" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input v-model="loginForm.password" type="password" placeholder="密码" prefix-icon="Lock" size="large" show-password />
            </el-form-item>
            <el-button type="primary" size="large" class="submit-btn" :loading="loading" native-type="submit">登录</el-button>
          </el-form>
          <p class="hint">管理员：admin / 123456 · 用户：demo / 123456</p>
        </el-tab-pane>
        <el-tab-pane label="注册" name="register">
          <el-form :model="regForm" :rules="regRules" ref="regRef" @submit.prevent="onRegister">
            <el-form-item prop="username">
              <el-input v-model="regForm.username" placeholder="账号" prefix-icon="User" size="large" />
            </el-form-item>
            <el-form-item prop="nickname">
              <el-input v-model="regForm.nickname" placeholder="昵称（可选）" size="large" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input v-model="regForm.password" type="password" placeholder="密码至少6位" prefix-icon="Lock" size="large" show-password />
            </el-form-item>
            <el-button type="primary" size="large" class="submit-btn" :loading="loading" native-type="submit">注册</el-button>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()
const tab = ref('login')
const loading = ref(false)
const loginRef = ref()
const regRef = ref()

const loginForm = reactive({ username: '', password: '' })
const regForm = reactive({ username: '', password: '', nickname: '' })
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}
const regRules = {
  ...rules,
  password: [{ required: true, min: 6, message: '密码至少6位', trigger: 'blur' }]
}

async function onLogin() {
  await loginRef.value.validate()
  loading.value = true
  try {
    const data = await auth.login(loginForm)
    ElMessage.success('登录成功')
    router.push(data.role === 'ADMIN' ? '/admin' : '/')
  } finally {
    loading.value = false
  }
}

async function onRegister() {
  await regRef.value.validate()
  loading.value = true
  try {
    await auth.register(regForm)
    ElMessage.success('注册成功')
    router.push('/')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1e40af 0%, #3b82f6 50%, #6366f1 100%);
  padding: 1rem;
}
.login-card {
  width: 100%;
  max-width: 420px;
  background: #fff;
  border-radius: 16px;
  padding: 2rem;
  box-shadow: 0 20px 60px rgba(15, 23, 42, 0.25);
}
.login-header { text-align: center; margin-bottom: 1.5rem; }
.login-header h1 { margin: 0; color: var(--text); font-size: 1.75rem; }
.login-header p { margin: 0.5rem 0 0; color: var(--text-muted); font-size: 0.9rem; }
.submit-btn { width: 100%; margin-top: 0.5rem; }
.hint { font-size: 0.8rem; color: var(--text-muted); text-align: center; margin-top: 1rem; }
</style>
