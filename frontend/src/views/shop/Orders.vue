<template>
  <div>
    <h2 class="page-title">我的订单</h2>
    <el-table :data="orders" v-loading="loading" stripe>
      <el-table-column prop="order_no" label="订单号" min-width="160" />
      <el-table-column prop="customer_name" label="客户地区" width="120" />
      <el-table-column label="金额" width="100">
        <template #default="{ row }">${{ Number(row.total_amount).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column prop="item_count" label="件数" width="80" />
      <el-table-column prop="status" label="状态" width="100" />
      <el-table-column prop="created_at" label="时间" min-width="160" />
      <el-table-column label="操作" width="100">
        <template #default="{ row }">
          <el-button link type="primary" @click="showDetail(row.order_id)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="pager" v-if="total > 0">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, prev, pager, next"
        background
        @current-change="load"
        @size-change="onSizeChange"
      />
    </div>
    <el-dialog v-model="dialogVisible" title="订单详情" width="640px">
      <el-descriptions v-if="detail" :column="2" border>
        <el-descriptions-item label="订单号">{{ detail.order_no }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ detail.status }}</el-descriptions-item>
        <el-descriptions-item label="总金额">${{ detail.total_amount }}</el-descriptions-item>
        <el-descriptions-item label="下单时间">{{ detail.created_at }}</el-descriptions-item>
        <template v-if="detail.carrier">
          <el-descriptions-item label="物流公司">{{ detail.carrier }}</el-descriptions-item>
          <el-descriptions-item label="运单号">{{ detail.tracking_no }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.ship_note" label="发货备注" :span="2">{{ detail.ship_note }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.shipped_at" label="发货时间" :span="2">{{ detail.shipped_at }}</el-descriptions-item>
        </template>
      </el-descriptions>
      <el-table v-if="detail?.items" :data="detail.items" style="margin-top: 1rem">
        <el-table-column prop="item_name" label="商品" />
        <el-table-column prop="quantity" label="数量" width="80" />
        <el-table-column prop="unit_price" label="单价" width="100" />
        <el-table-column prop="subtotal" label="小计" width="100" />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { orderApi } from '@/api'

const loading = ref(false)
const orders = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const dialogVisible = ref(false)
const detail = ref(null)

onMounted(load)

async function load() {
  loading.value = true
  try {
    const res = await orderApi.list({ page: page.value, size: pageSize.value })
    orders.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

function onSizeChange() {
  page.value = 1
  load()
}

async function showDetail(id) {
  const res = await orderApi.detail(id)
  detail.value = res.data
  dialogVisible.value = true
}
</script>

<style scoped>
.pager { display: flex; justify-content: center; margin-top: 1rem; }
</style>
