<template>
  <div>
    <h2 class="page-title">智能数据问答</h2>
    <p class="subtitle">{{ consumer ? '用自然语言了解哪些商品更受欢迎，帮你选购参考。' : '基于 Langchain4j 智能体，用自然语言查询购物行为数据并给出分析结论。' }}</p>
    <el-card>
      <div class="chips">
        <el-tag v-for="q in samples" :key="q" class="chip" @click="question = q">{{ q }}</el-tag>
      </div>
      <el-input
        v-model="question"
        type="textarea"
        :rows="3"
        :placeholder="placeholder"
      />
      <el-button type="primary" class="ask-btn" :loading="loading" @click="ask">提问</el-button>
      <AnswerPanel
        v-if="result"
        :answer="result.answer"
        :columns="result.columns"
        :rows="result.rows"
        :consumer="consumer"
        :return-from="returnFrom"
      />
    </el-card>
  </div>
</template>

<script setup>
defineOptions({ name: 'ShopQa' })

import { computed, ref, watch } from 'vue'
import { qaApi } from '@/api'
import { useWorkspaceCache } from '@/stores/workspaceCache'
import AnswerPanel from '@/components/AnswerPanel.vue'

const props = defineProps({
  consumer: { type: Boolean, default: true },
  /** 跳转商品详情后，返回时回到的页面标识 */
  returnFrom: { type: String, default: 'qa' }
})

const cache = useWorkspaceCache()
const cacheKey = computed(() => (props.consumer ? 'userQa' : 'adminQa'))

const question = ref('')
const loading = ref(false)
const result = ref(null)

function restoreFromCache() {
  const slot = cache[cacheKey.value]
  question.value = slot.question
  result.value = slot.result
}

watch(cacheKey, restoreFromCache, { immediate: true })
watch(question, (v) => {
  cache[cacheKey.value].question = v
})

const samples = computed(() =>
  props.consumer
    ? ['什么商品卖得最好？', '夏季有哪些热卖款？', '哪种颜色最受欢迎？', '哪个品类最受欢迎？']
    : ['什么商品卖得最好？', '哪个品类销售额最高？', '会员和非会员谁消费更多？', '哪种支付方式最受欢迎？']
)

const placeholder = computed(() =>
  props.consumer
    ? '例如：我想买一件夏季的衣服，哪些卖得特别好？'
    : '例如：什么商品卖得最好？哪个地区消费最高？'
)

async function ask() {
  loading.value = true
  try {
    const res = await qaApi.chat(question.value, props.consumer)
    result.value = res.data
    cache[cacheKey.value].result = res.data
    console.info('[智能问答]', {
      consumer: props.consumer,
      mode: res.data?.mode,
      querySource: res.data?.querySource,
      columns: res.data?.columns,
      rowCount: res.data?.rows?.length ?? 0
    })
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.subtitle { color: var(--text-muted); margin: -0.5rem 0 1rem; }
.chips { display: flex; flex-wrap: wrap; gap: 0.5rem; margin-bottom: 1rem; }
.chip { cursor: pointer; }
.ask-btn { margin-top: 1rem; }
</style>
