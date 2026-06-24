<template>
  <el-container class="admin-layout">
    <el-aside width="240px" class="aside">
      <div class="aside-brand">
        <el-icon :size="20"><DataAnalysis /></el-icon>
        <span>购物智析 · 管理端</span>
      </div>
      <el-menu :default-active="active" router background-color="#0f172a" text-color="#94a3b8" active-text-color="#fff">
        <el-menu-item index="/admin"><el-icon><Odometer /></el-icon>数据仪表盘</el-menu-item>
        <el-menu-item index="/admin/products"><el-icon><Goods /></el-icon>商品管理</el-menu-item>
        <el-menu-item index="/admin/orders"><el-icon><List /></el-icon>订单管理</el-menu-item>
        <el-menu-item index="/admin/query"><el-icon><Search /></el-icon>Text2SQL 查询</el-menu-item>
        <el-menu-item index="/admin/report"><el-icon><Document /></el-icon>智能报告</el-menu-item>
        <el-menu-item index="/admin/qa"><el-icon><ChatDotRound /></el-icon>智能体问答</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="admin-header">
        <span class="page-title">{{ pageTitle }}</span>
        <div class="actions">
          <el-button text @click="$router.push('/')">前往商城</el-button>
          <el-button type="danger" plain size="small" @click="logout">退出</el-button>
        </div>
      </el-header>
      <el-main>
        <router-view v-slot="{ Component, route }">
          <keep-alive :include="ADMIN_KEEP_ALIVE">
            <component :is="Component" v-if="route.meta.keepAlive" :key="route.name" />
          </keep-alive>
          <component :is="Component" v-if="!route.meta.keepAlive" :key="route.fullPath" />
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useWorkspaceCache } from '@/stores/workspaceCache'
import { authApi } from '@/api'
import { ADMIN_KEEP_ALIVE } from '@/constants/keepAlive'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const active = computed(() => route.path)

const titles = {
  '/admin': '数据仪表盘',
  '/admin/products': '商品管理',
  '/admin/orders': '订单管理',
  '/admin/query': 'Text2SQL 智能查询',
  '/admin/report': '智能分析报告',
  '/admin/qa': '智能体数据问答'
}
const pageTitle = computed(() => titles[route.path] || '管理后台')

async function logout() {
  try { await authApi.logout() } catch { /* ignore */ }
  useWorkspaceCache().clearAdmin()
  useWorkspaceCache().clearUser()
  auth.logout()
  router.push('/login')
}
</script>

<style scoped>
.admin-layout { min-height: 100vh; }
.aside { background: var(--sidebar-bg); }
.aside-brand {
  display: flex; align-items: center; gap: 0.5rem;
  color: #fff; font-weight: 600; padding: 1.25rem 1rem; font-size: 0.95rem;
}
.admin-header {
  display: flex; justify-content: space-between; align-items: center;
  background: #fff; border-bottom: 1px solid #e2e8f0;
}
.actions { display: flex; gap: 0.5rem; align-items: center; }
:deep(.el-menu) { border-right: none; }
:deep(.el-menu-item.is-active) { background: linear-gradient(90deg, #1e40af, #3b82f6) !important; }
</style>
