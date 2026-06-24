<template>
  <div v-loading="loading" class="detail-page">
    <el-page-header @back="goBack" content="商品详情" />
    <el-card v-if="product" class="detail-card">
      <el-row :gutter="24" class="detail-row">
        <el-col :md="10">
          <div class="cover" :class="{ 'cover--has-img': product.coverUrl }">
            <el-image
              v-if="product.coverUrl"
              :src="product.coverUrl"
              :alt="product.itemName"
              :preview-src-list="[product.coverUrl]"
              preview-teleported
              fit="contain"
              class="cover-img"
            />
            <span v-else class="cover-placeholder">{{ product.itemName?.[0] }}</span>
            <span v-if="product.coverUrl" class="zoom-hint">点击放大查看</span>
          </div>
        </el-col>
        <el-col :md="14">
          <h1>{{ product.itemName }}</h1>
          <p class="desc">{{ product.description || '精选好物，品质保障。' }}</p>
          <el-descriptions :column="2" border class="info">
            <el-descriptions-item label="品类">{{ product.category }}</el-descriptions-item>
            <el-descriptions-item label="尺码">{{ product.size }}</el-descriptions-item>
            <el-descriptions-item label="颜色">{{ product.color }}</el-descriptions-item>
            <el-descriptions-item label="历史销量">{{ product.sales || 0 }}</el-descriptions-item>
            <el-descriptions-item label="库存">{{ product.stock }}</el-descriptions-item>
            <el-descriptions-item label="历史销售额">${{ product.revenue || 0 }}</el-descriptions-item>
          </el-descriptions>
          <div class="buy-row">
            <span class="price">${{ Number(product.price || 0).toFixed(2) }}</span>
            <el-input-number v-model="qty" :min="1" :max="product.stock" />
            <el-button type="primary" size="large" :disabled="!product.stock" @click="addToCart">加入购物车</el-button>
          </div>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { productApi } from '@/api'
import { RETURN_FROM_ROUTES } from '@/utils/productLink'
import { useCartStore } from '@/stores/cart'

const route = useRoute()
const router = useRouter()
const cart = useCartStore()
const loading = ref(false)
const product = ref(null)
const qty = ref(1)

onMounted(async () => {
  loading.value = true
  try {
    const res = await productApi.detail(route.params.id)
    product.value = res.data
  } finally {
    loading.value = false
  }
})

function goBack() {
  const target = RETURN_FROM_ROUTES[route.query.from]
  if (target) {
    router.push(target)
    return
  }
  if (window.history.length > 1) {
    router.back()
    return
  }
  router.push('/')
}

function addToCart() {
  cart.add(product.value, qty.value)
  ElMessage.success('已加入购物车')
}
</script>

<style scoped>
.detail-page {
  min-height: calc(100vh - 64px - 3rem);
}
.detail-card {
  margin-top: 1rem;
  border-radius: var(--radius);
}
.detail-row {
  align-items: flex-start;
}
.cover {
  width: 100%;
  height: min(560px, calc(100vh - 180px));
  min-height: 360px;
  border-radius: 12px;
  background: linear-gradient(135deg, #1e40af22, #3b82f644);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  position: relative;
}
.cover--has-img {
  cursor: zoom-in;
  background: #f8fafc;
}
.cover-placeholder {
  font-size: 5rem;
  font-weight: 700;
  color: var(--primary);
}
.cover-img {
  width: 100%;
  height: 100%;
}
.cover :deep(.el-image) {
  width: 100%;
  height: 100%;
}
.cover :deep(.el-image__inner) {
  cursor: zoom-in;
}
.zoom-hint {
  position: absolute;
  bottom: 12px;
  right: 12px;
  padding: 4px 10px;
  font-size: 12px;
  color: #fff;
  background: rgba(15, 23, 42, 0.55);
  border-radius: 6px;
  pointer-events: none;
  opacity: 0;
  transition: opacity 0.2s;
}
.cover--has-img:hover .zoom-hint {
  opacity: 1;
}
h1 { margin: 0 0 0.5rem; color: var(--text); }
.desc { color: var(--text-muted); margin-bottom: 1rem; }
.info { margin-bottom: 0; }
.buy-row {
  display: flex;
  align-items: center;
  gap: 1rem;
  flex-wrap: wrap;
  margin-top: 1.5rem;
  padding-top: 1.25rem;
  border-top: 1px solid #e2e8f0;
}
.price { font-size: 2rem; font-weight: 700; color: var(--accent); }

@media (max-width: 768px) {
  .cover {
    height: 360px;
    min-height: 280px;
    margin-bottom: 1rem;
  }
}
</style>
