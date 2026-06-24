import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi } from '@/api'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('token') || '')
  const username = ref(localStorage.getItem('username') || '')
  const nickname = ref(localStorage.getItem('nickname') || '')
  const role = ref(localStorage.getItem('role') || '')
  const customerId = ref(localStorage.getItem('customerId') || '')

  const isAdmin = computed(() => role.value === 'ADMIN')
  const isLoggedIn = computed(() => !!token.value)

  function persist(data) {
    token.value = data.token || token.value
    username.value = data.username
    nickname.value = data.nickname || data.username
    role.value = data.role
    customerId.value = data.customerId ?? ''
    localStorage.setItem('token', token.value)
    localStorage.setItem('username', username.value)
    localStorage.setItem('nickname', nickname.value)
    localStorage.setItem('role', role.value)
    localStorage.setItem('customerId', String(customerId.value))
  }

  async function login(form) {
    const res = await authApi.login(form)
    persist(res.data)
    return res.data
  }

  async function register(form) {
    const res = await authApi.register(form)
    persist(res.data)
    return res.data
  }

  function logout() {
    token.value = ''
    username.value = ''
    nickname.value = ''
    role.value = ''
    customerId.value = ''
    ;['token', 'username', 'nickname', 'role', 'customerId'].forEach((k) => localStorage.removeItem(k))
  }

  return { token, username, nickname, role, customerId, isAdmin, isLoggedIn, login, register, logout, persist }
})
