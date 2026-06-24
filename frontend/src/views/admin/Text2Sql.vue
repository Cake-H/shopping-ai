<template>
  <div>
    <el-card>
      <el-input v-model="question" type="textarea" :rows="2" placeholder="用自然语言描述查询需求..." />
      <div class="chips">
        <el-tag v-for="q in samples" :key="q" class="chip" @click="question = q">{{ q }}</el-tag>
      </div>
      <el-button type="primary" :loading="loading" @click="run">生成并执行 SQL</el-button>
    </el-card>
    <el-card v-if="result" style="margin-top: 1rem">
      <el-table :data="result.rows" max-height="400">
        <el-table-column v-for="col in result.columns" :key="col" :prop="col" :label="col" min-width="100" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
defineOptions({ name: 'AdminText2Sql' })

import { onMounted, ref, watch } from 'vue'
import { queryApi } from '@/api'
import { useWorkspaceCache } from '@/stores/workspaceCache'

const cache = useWorkspaceCache()
const question = ref('')
const loading = ref(false)
const result = ref(null)

onMounted(() => {
  question.value = cache.adminText2Sql.question
  result.value = cache.adminText2Sql.result
})

watch(question, (v) => {
  cache.adminText2Sql.question = v
})

const samples = [
  '按品类统计销售额',
  '哪个季节销售额最高',
  '库存低于50的商品有哪些',
  '销售额最低的5个商品'
]

async function run() {
  loading.value = true
  try {
    const res = await queryApi.ask(question.value)
    result.value = res.data
    cache.adminText2Sql.result = res.data
    console.info('[Text2SQL] 来源:', res.data.source)
    console.info('[Text2SQL] SQL:', res.data.sql)
    console.info('[Text2SQL] 说明:', res.data.explanation)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.chips { display: flex; flex-wrap: wrap; gap: 0.5rem; margin: 1rem 0; }
.chip { cursor: pointer; }
</style>
