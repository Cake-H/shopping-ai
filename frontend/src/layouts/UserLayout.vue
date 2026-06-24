<template>
  <el-container class="user-layout">
    <el-header class="header">
      <div class="brand" @click="$router.push('/')">
        <el-icon :size="22"><ShoppingBag /></el-icon>
        <span>购物智析商城</span>
      </div>
      <el-menu mode="horizontal" :ellipsis="false" router :default-active="active" class="nav-menu">
        <el-menu-item index="/">商品浏览</el-menu-item>
        <el-menu-item index="/orders">我的订单</el-menu-item>
        <el-menu-item index="/qa">智能问答</el-menu-item>
      </el-menu>
      <div class="header-actions">
        <el-badge :value="cart.totalCount" :hidden="!cart.totalCount" class="cart-badge">
          <el-button type="primary" plain :icon="ShoppingCart" @click="$router.push('/cart')">购物车</el-button>
        </el-badge>
        <el-dropdown>
          <span class="user-entry">
            <el-avatar :size="32">{{ auth.nickname?.[0] || 'U' }}</el-avatar>
            <span>{{ auth.nickname }}</span>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item v-if="auth.isAdmin" @click="$router.push('/admin')">管理后台</el-dropdown-item>
              <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </el-header>
    <el-main class="main">
      <router-view v-slot="{ Component, route }">
        <keep-alive :include="USER_KEEP_ALIVE">
          <component :is="Component" v-if="route.meta.keepAlive" :key="route.name" />
        </keep-alive>
        <component :is="Component" v-if="!route.meta.keepAlive" :key="route.fullPath" />
      </router-view>
    </el-main>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ShoppingBag, ShoppingCart } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useCartStore } from '@/stores/cart'
import { authApi } from '@/api'
import { ElMessage } from 'element-plus'
import { useWorkspaceCache } from '@/stores/workspaceCache'
import { USER_KEEP_ALIVE } from '@/constants/keepAlive'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const cart = useCartStore()
const active = computed(() => '/' + (route.path.split('/')[1] || ''))

async function handleLogout() {
  try { await authApi.logout() } catch { /* ignore */ }
  useWorkspaceCache().clearAdmin()
  useWorkspaceCache().clearUser()
  auth.logout()
  ElMessage.success('已退出')
  router.push('/login')
}
</script>

<style scoped>
.user-layout { min-height: 100vh; }
.header {
  display: flex;
  align-items: center;
  gap: 1rem;
  background: #fff;
  border-bottom: 1px solid #e2e8f0;
  padding: 0 1.5rem;
  height: 64px;
}
.brand {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-weight: 700;
  color: var(--primary);
  cursor: pointer;
  white-space: nowrap;
}
.nav-menu { flex: 1; border-bottom: none; }
.header-actions { display: flex; align-items: center; gap: 1rem; }
.user-entry { display: flex; align-items: center; gap: 0.5rem; cursor: pointer; }
.main { max-width: 1280px; margin: 0 auto; width: 100%; padding: 1.5rem; }
.cart-badge { margin-right: 0.5rem; }
</style>
