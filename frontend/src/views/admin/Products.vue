<template>
  <div>
    <div class="toolbar">
      <el-input
        v-model="keyword"
        placeholder="搜索商品名称"
        clearable
        style="width: 220px"
        @keyup.enter="search"
        @clear="search"
      />
      <el-select v-model="category" placeholder="品类筛选" clearable style="width: 140px" @change="search">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>
      <el-button @click="search">查询</el-button>
      <el-button type="primary" :icon="Plus" @click="openDialog()">新增商品</el-button>
    </div>
    <el-table :data="products" v-loading="loading" stripe>
      <el-table-column prop="productId" label="ID" width="70" />
      <el-table-column label="封面" width="80">
        <template #default="{ row }">
          <img v-if="row.coverUrl" :src="row.coverUrl" class="thumb" alt="" />
          <span v-else class="no-cover">无</span>
        </template>
      </el-table-column>
      <el-table-column prop="itemName" label="商品名称" min-width="120" />
      <el-table-column prop="category" label="品类" width="90" />
      <el-table-column prop="size" label="尺码" width="80" />
      <el-table-column prop="color" label="颜色" width="80" />
      <el-table-column label="售价" width="90">
        <template #default="{ row }">${{ Number(row.price).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column prop="stock" label="库存" width="80" />
      <el-table-column prop="sales" label="销量(笔)" width="88" />
      <el-table-column label="历史销售额" width="110">
        <template #default="{ row }">${{ Number(row.revenue || 0).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="pager">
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

    <el-dialog v-model="visible" :title="form.productId ? '编辑商品' : '新增商品'" width="520px" destroy-on-close>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="90px">
        <el-form-item label="商品名称" prop="itemName">
          <el-input v-model="form.itemName" />
        </el-form-item>
        <el-form-item label="品类" prop="category">
          <el-select v-model="form.category" style="width: 100%">
            <el-option v-for="c in ['服装','鞋履','外套','配饰']" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="尺码" prop="size">
          <el-select v-model="form.size" style="width: 100%">
            <el-option v-for="s in ['小码','中码','大码','加大码']" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <el-form-item label="颜色" prop="color">
          <el-input v-model="form.color" />
        </el-form-item>
        <el-form-item label="售价" prop="price">
          <el-input-number v-model="form.price" :min="0.01" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="库存" prop="stock">
          <el-input-number v-model="form.stock" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="封面图">
          <el-upload :auto-upload="false" :show-file-list="false" accept="image/*" @change="onCoverChange">
            <img v-if="coverPreview" :src="coverPreview" class="cover-preview" />
            <el-button v-else type="primary" plain>选择图片</el-button>
          </el-upload>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
defineOptions({ name: 'AdminProducts' })
import { ref, reactive, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { productApi } from '@/api'

const loading = ref(false)
const saving = ref(false)
const products = ref([])
const categories = ref([])
const keyword = ref('')
const category = ref('')
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const visible = ref(false)
const formRef = ref()
const coverFile = ref(null)
const coverPreview = ref('')
const form = reactive({
  productId: null, itemName: '', category: '服装', size: '中码', color: '黑色',
  price: 59, stock: 100, description: ''
})
const rules = {
  itemName: [{ required: true, message: '必填', trigger: 'blur' }],
  category: [{ required: true, message: '必选', trigger: 'change' }],
  size: [{ required: true, message: '必选', trigger: 'change' }],
  color: [{ required: true, message: '必填', trigger: 'blur' }],
  price: [{ required: true, message: '必填', trigger: 'blur' }],
  stock: [{ required: true, message: '必填', trigger: 'blur' }]
}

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

function openDialog(row) {
  coverFile.value = null
  coverPreview.value = row?.coverUrl || ''
  if (row) {
    Object.assign(form, { ...row, price: Number(row.price) })
  } else {
    Object.assign(form, {
      productId: null, itemName: '', category: '服装', size: '中码', color: '黑色',
      price: 59, stock: 100, description: ''
    })
    coverPreview.value = ''
  }
  visible.value = true
}

function onCoverChange(uploadFile) {
  coverFile.value = uploadFile.raw
  coverPreview.value = URL.createObjectURL(uploadFile.raw)
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    const payload = {
      itemName: form.itemName, category: form.category, size: form.size, color: form.color,
      price: form.price, stock: form.stock, description: form.description
    }
    let productId = form.productId
    if (form.productId) {
      await productApi.update(form.productId, payload)
      ElMessage.success('更新成功')
    } else {
      const res = await productApi.create(payload)
      productId = res.data.productId
      ElMessage.success('新增成功')
      page.value = 1
    }
    if (coverFile.value && productId) {
      await productApi.uploadCover(productId, coverFile.value)
    }
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确定删除「${row.itemName}」？`, '确认')
  await productApi.remove(row.productId)
  ElMessage.success('已删除')
  load()
}
</script>

<style scoped>
.toolbar { display: flex; gap: 0.75rem; margin-bottom: 1rem; flex-wrap: wrap; align-items: center; }
.pager { display: flex; justify-content: flex-end; margin-top: 1rem; }
.thumb { width: 48px; height: 48px; object-fit: cover; border-radius: 6px; }
.no-cover { color: #94a3b8; font-size: 12px; }
.cover-preview { width: 120px; height: 120px; object-fit: cover; border-radius: 8px; }
</style>
