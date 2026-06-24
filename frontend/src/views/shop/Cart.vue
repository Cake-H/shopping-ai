<template>
  <div>
    <h2 class="page-title">购物车</h2>
    <el-card v-if="cart.items.length">
      <el-table :data="cart.items">
        <el-table-column prop="itemName" label="商品" />
        <el-table-column prop="category" label="品类" width="100" />
        <el-table-column label="单价" width="100">
          <template #default="{ row }">${{ Number(row.price).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="数量" width="140">
          <template #default="{ row }">
            <el-input-number v-model="row.quantity" :min="1" size="small" @change="cart.updateQty(row.productId, row.quantity)" />
          </template>
        </el-table-column>
        <el-table-column label="小计" width="100">
          <template #default="{ row }">${{ (row.quantity * row.price).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="80">
          <template #default="{ row }">
            <el-button type="danger" link @click="cart.remove(row.productId)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="checkout">
        <span>合计：<strong class="total">${{ cart.totalAmount.toFixed(2) }}</strong></span>
        <el-button type="primary" size="large" :loading="submitting" @click="checkout">提交订单</el-button>
      </div>
    </el-card>
    <el-empty v-else description="购物车是空的">
      <el-button type="primary" @click="$router.push('/')">去逛逛</el-button>
    </el-empty>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useCartStore } from '@/stores/cart'
import { orderApi } from '@/api'

const cart = useCartStore()
const router = useRouter()
const submitting = ref(false)

async function checkout() {
  submitting.value = true
  try {
    const items = cart.items.map((i) => ({ productId: i.productId, quantity: i.quantity }))
    const res = await orderApi.create({ items })
    cart.clear()
    ElMessage.success(`下单成功：${res.data.orderNo}`)
    router.push('/orders')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.checkout { display: flex; justify-content: flex-end; align-items: center; gap: 1.5rem; margin-top: 1.5rem; }
.total { font-size: 1.5rem; color: var(--accent); }
</style>
