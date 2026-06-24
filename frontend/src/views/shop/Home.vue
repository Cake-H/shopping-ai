<template>
  <div>
    <div class="toolbar">
      <el-input
        v-model="keyword"
        placeholder="搜索商品名称..."
        clearable
        style="max-width: 320px"
        :prefix-icon="Search"
        @keyup.enter="search"
        @clear="search"
      />
      <el-select v-model="category" placeholder="品类筛选" clearable style="width: 140px" @change="search">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>
      <el-button type="primary" @click="search">搜索</el-button>
    </div>
    <el-row :gutter="16" v-loading="loading">
      <el-col v-for="p in products" :key="p.productId" :xs="24" :sm="12" :md="8" :lg="6">
        <el-card class="product-card" shadow="hover" @click="$router.push(`/product/${p.productId}`)">
          <div class="product-cover">
            <img v-if="p.coverUrl" :src="p.coverUrl" :alt="p.itemName" class="cover-img" />
            <span v-else>{{ p.itemName?.[0] }}</span>
          </div>
          <h3>{{ p.itemName }}</h3>
          <p class="meta">{{ p.category }} · {{ p.size }} · {{ p.color }}</p>
          <div class="footer">
            <span class="price">${{ Number(p.price || 0).toFixed(2) }}</span>
            <el-tag size="small" :type="p.stock > 0 ? 'success' : 'danger'">{{ p.stock > 0 ? `库存 ${p.stock}` : '缺货' }}</el-tag>
          </div>
        </el-card>
      </el-col>
    </el-row>
    <el-empty v-if="!loading && !products.length" description="暂无商品" />
    <div class="pager" v-if="total > 0">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[12, 24, 48]"
        layout="total, sizes, prev, pager, next"
        background
        @current-change="load"
        @size-change="onSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { productApi } from '@/api'

const loading = ref(false)
const products = ref([])
const categories = ref([])
const keyword = ref('')
const category = ref('')
const page = ref(1)
const pageSize = ref(12)
const total = ref(0)

onMounted(async () => {
  const catRes = await productApi.categories()
  categories.value = catRes.data || []
  await load()
})

async function load() {
  loading.value = true
  try {
    const res = await productApi.list({
      page: page.value,
      size: pageSize.value,
      keyword: keyword.value || undefined,
      category: category.value || undefined,
      sort: 'newest'
    })
    products.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function onSizeChange() {
  page.value = 1
  load()
}
</script>

<style scoped>
.toolbar { display: flex; gap: 1rem; margin-bottom: 1.5rem; flex-wrap: wrap; align-items: center; }
.product-card { cursor: pointer; margin-bottom: 1rem; border-radius: var(--radius); }
.product-cover {
  height: 120px; border-radius: 8px;
  background: linear-gradient(135deg, #dbeafe, #eff6ff);
  display: flex; align-items: center; justify-content: center;
  font-size: 2.5rem; font-weight: 700; color: var(--primary);
  margin-bottom: 0.75rem; overflow: hidden;
}
.cover-img { width: 100%; height: 100%; object-fit: cover; }
.product-card h3 { margin: 0 0 0.25rem; font-size: 1rem; color: var(--text); }
.meta { margin: 0; font-size: 0.85rem; color: var(--text-muted); }
.footer { display: flex; justify-content: space-between; align-items: center; margin-top: 0.75rem; }
.price { font-size: 1.25rem; font-weight: 700; color: var(--accent); }
.pager { display: flex; justify-content: center; margin-top: 1.5rem; }
</style>
