<template>
  <div>
    <el-table :data="orders" v-loading="loading" stripe>
      <el-table-column prop="order_no" label="订单号" min-width="160" />
      <el-table-column prop="customer_name" label="客户地区" width="120" />
      <el-table-column label="金额" width="100">
        <template #default="{ row }">${{ Number(row.total_amount).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column prop="item_count" label="件数" width="80" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="物流" min-width="140">
        <template #default="{ row }">
          <span v-if="row.carrier">{{ row.carrier }} / {{ row.tracking_no }}</span>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
      <el-table-column prop="created_at" label="时间" min-width="160" />
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="row.status === '已下单'"
            link
            type="primary"
            @click="openShip(row)"
          >发货</el-button>
          <span v-else class="muted">已处理</span>
        </template>
      </el-table-column>
    </el-table>
    <div class="pager" v-if="total > 0">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        background
        @current-change="load"
        @size-change="onSizeChange"
      />
    </div>

    <el-dialog v-model="shipVisible" title="填写发货信息" width="480px" destroy-on-close>
      <el-form :model="shipForm" :rules="shipRules" ref="shipFormRef" label-width="90px">
        <el-form-item label="订单号">
          <span>{{ shipForm.orderNo }}</span>
        </el-form-item>
        <el-form-item label="物流公司" prop="carrier">
          <el-select v-model="shipForm.carrier" placeholder="选择物流公司" style="width: 100%">
            <el-option v-for="c in carriers" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="运单号" prop="trackingNo">
          <el-input v-model="shipForm.trackingNo" placeholder="请输入运单号" />
        </el-form-item>
        <el-form-item label="发货备注">
          <el-input v-model="shipForm.shipNote" type="textarea" :rows="2" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="shipVisible = false">取消</el-button>
        <el-button type="primary" :loading="shipping" @click="confirmShip">确认发货</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
defineOptions({ name: 'AdminOrders' })

import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { orderApi } from '@/api'

const loading = ref(false)
const orders = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

const shipVisible = ref(false)
const shipping = ref(false)
const shipFormRef = ref()
const shipForm = ref({ orderId: null, orderNo: '', carrier: '', trackingNo: '', shipNote: '' })
const carriers = ['顺丰速运', '中通快递', '圆通速递', '韵达快递', '京东物流', '邮政 EMS']

const shipRules = {
  carrier: [{ required: true, message: '请选择物流公司', trigger: 'change' }],
  trackingNo: [{ required: true, message: '请输入运单号', trigger: 'blur' }]
}

onMounted(load)

function statusType(status) {
  if (status === '已发货') return 'success'
  if (status === '已下单') return 'warning'
  return 'info'
}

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

function openShip(row) {
  shipForm.value = {
    orderId: row.order_id,
    orderNo: row.order_no,
    carrier: '',
    trackingNo: '',
    shipNote: ''
  }
  shipVisible.value = true
}

async function confirmShip() {
  await shipFormRef.value.validate()
  shipping.value = true
  try {
    await orderApi.ship(shipForm.value.orderId, {
      carrier: shipForm.value.carrier,
      trackingNo: shipForm.value.trackingNo,
      shipNote: shipForm.value.shipNote || undefined
    })
    ElMessage.success('发货成功')
    shipVisible.value = false
    load()
  } finally {
    shipping.value = false
  }
}
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 1rem; }
.muted { color: #94a3b8; font-size: 13px; }
</style>
