import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useWorkspaceCache, isUserMainPath, isAdminPath } from '@/stores/workspaceCache'

const adminKeepAlive = {
  keepAlive: true
}

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: () => import('@/views/Login.vue'), meta: { public: true } },
    {
      path: '/',
      component: () => import('@/layouts/UserLayout.vue'),
      meta: { role: 'USER' },
      children: [
        { path: '', name: 'shop', component: () => import('@/views/shop/Home.vue') },
        { path: 'product/:id', name: 'product-detail', component: () => import('@/views/shop/ProductDetail.vue') },
        { path: 'cart', name: 'cart', component: () => import('@/views/shop/Cart.vue') },
        { path: 'orders', name: 'orders', component: () => import('@/views/shop/Orders.vue') },
        { path: 'qa', name: 'qa', component: () => import('@/views/shop/Qa.vue'), meta: { keepAlive: true } }
      ]
    },
    {
      path: '/admin',
      component: () => import('@/layouts/AdminLayout.vue'),
      meta: { role: 'ADMIN' },
      children: [
        { path: '', name: 'admin-dashboard', component: () => import('@/views/admin/Dashboard.vue'), meta: adminKeepAlive },
        { path: 'products', name: 'admin-products', component: () => import('@/views/admin/Products.vue'), meta: adminKeepAlive },
        { path: 'orders', name: 'admin-orders', component: () => import('@/views/admin/Orders.vue'), meta: adminKeepAlive },
        { path: 'query', name: 'admin-query', component: () => import('@/views/admin/Text2Sql.vue'), meta: adminKeepAlive },
        { path: 'report', name: 'admin-report', component: () => import('@/views/admin/Report.vue'), meta: adminKeepAlive },
        { path: 'qa', name: 'admin-qa', component: () => import('@/views/admin/QaAdmin.vue'), meta: adminKeepAlive }
      ]
    },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
})

router.beforeEach((to, from) => {
  const auth = useAuthStore()
  if (to.meta.public) {
    if (auth.isLoggedIn && to.name === 'login') {
      return auth.isAdmin ? '/admin' : '/'
    }
    return true
  }
  if (!auth.isLoggedIn) return '/login'
  if (to.meta.role === 'ADMIN' && !auth.isAdmin) return '/'

  const cache = useWorkspaceCache()
  if (isUserMainPath(to.path) && isAdminPath(from.path)) {
    cache.clearAdmin()
  }
  if (isAdminPath(to.path) && isUserMainPath(from.path)) {
    cache.clearUser()
  }

  return true
})

export default router
