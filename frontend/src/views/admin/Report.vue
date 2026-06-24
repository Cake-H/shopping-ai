<template>
  <div>
    <div class="toolbar">
      <el-button type="primary" :disabled="busy" @click="generate">生成智能分析报告</el-button>
      <el-button :disabled="!report || busy" @click="exportWord">导出 Word</el-button>
    </div>

    <el-card v-if="progressVisible" class="progress-card" shadow="never">
      <div class="progress-head">
        <el-icon class="progress-icon is-loading"><Loading /></el-icon>
        <div>
          <div class="progress-title">{{ progressTitle }}</div>
          <div class="progress-hint">{{ progressHint }}</div>
        </div>
      </div>
      <el-progress
        :percentage="progressPercent"
        :stroke-width="10"
        striped
        striped-flow
        :duration="12"
      />
      <p class="progress-tip">智能体正在分析数据，预计需要 15～25 秒，请勿关闭页面</p>
    </el-card>

    <el-card v-if="report" style="margin-top: 1rem">
      <p v-if="report.modelStatus" class="model-status">{{ report.modelStatus }}</p>

      <h3>执行摘要</h3>
      <p>{{ report.summary }}</p>

      <template v-if="report.sections?.length">
        <div v-for="(section, i) in report.sections" :key="i" class="section-block">
          <h3>{{ section.title }}</h3>
          <ul>
            <li v-for="(item, j) in section.items" :key="j">{{ item }}</li>
          </ul>
        </div>
      </template>
      <template v-else-if="report.insights?.length">
        <h3>数据洞察</h3>
        <el-timeline>
          <el-timeline-item v-for="(item, i) in report.insights" :key="i" type="primary">{{ item }}</el-timeline-item>
        </el-timeline>
      </template>

      <h3>运营建议</h3>
      <ul>
        <li v-for="(item, i) in report.recommendations" :key="i">{{ item }}</li>
      </ul>

      <el-divider />
      <el-row :gutter="16">
        <el-col :span="6" v-for="m in metrics" :key="m.label">
          <el-statistic :title="m.label" :value="m.value" />
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup>
defineOptions({ name: 'AdminReport' })

import { computed, onMounted, ref } from 'vue'
import { Loading } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { analyticsApi } from '@/api'
import { useWorkspaceCache } from '@/stores/workspaceCache'
import { useSimulatedProgress } from '@/composables/useSimulatedProgress'

const cache = useWorkspaceCache()
const { visible, progress, statusText, title, run: runWithProgress } = useSimulatedProgress()

const progressVisible = computed(() => visible.value)
const progressPercent = computed(() => Math.floor(progress.value))
const progressTitle = computed(() => title.value)
const progressHint = computed(() => statusText.value)

const loading = ref(false)
const exporting = ref(false)
const report = ref(null)
const metrics = ref([])

const busy = computed(() => loading.value || exporting.value || visible.value)

const GENERATE_STAGES = [
  '正在查询数据库中的经营指标…',
  '智能体正在调用分析工具…',
  '正在生成六维经营分析报告…',
  '正在整理执行摘要与运营建议…'
]

const EXPORT_STAGES = [
  '正在读取报告内容…',
  '正在排版 Word 文档结构…',
  '正在写入图表与章节…',
  '即将完成下载…'
]

onMounted(() => {
  if (cache.adminReport.report) {
    report.value = cache.adminReport.report
    metrics.value = cache.adminReport.metrics
  }
})

async function generate() {
  loading.value = true
  try {
    const res = await runWithProgress(() => analyticsApi.report(), {
      title: '正在生成智能分析报告',
      hint: GENERATE_STAGES[0],
      stages: GENERATE_STAGES
    })
    report.value = res.data
    fillMetrics(res.data)
    cache.adminReport.report = res.data
    cache.adminReport.metrics = metrics.value
    ElMessage.success('报告已生成')
  } catch {
    ElMessage.error('报告生成失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

function fillMetrics(data) {
  const ov = data.metrics?.overview || {}
  metrics.value = [
    { label: '总记录', value: ov.records },
    { label: '客户数', value: ov.customers },
    { label: '总销售额', value: ov.revenue },
    { label: '平均评分', value: ov.avg_rating }
  ].filter((x) => x.value != null)
}

async function exportWord() {
  exporting.value = true
  try {
    const blob = await runWithProgress(() => analyticsApi.exportReport(), {
      title: '正在导出 Word 报告',
      hint: EXPORT_STAGES[0],
      stages: EXPORT_STAGES
    })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `购物行为智能分析报告_${Date.now()}.docx`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('报告已导出')
  } catch {
    ElMessage.error('导出失败，请先生成报告')
  } finally {
    exporting.value = false
  }
}
</script>

<style scoped>
.toolbar { display: flex; gap: 0.75rem; }
.progress-card {
  margin-top: 1rem;
  border: 1px solid #bfdbfe;
  background: linear-gradient(180deg, #f8fbff 0%, #fff 100%);
  border-radius: 12px;
}
.progress-head {
  display: flex;
  align-items: flex-start;
  gap: 0.75rem;
  margin-bottom: 1rem;
}
.progress-icon {
  font-size: 1.35rem;
  color: var(--primary);
  margin-top: 0.15rem;
}
.progress-title {
  font-weight: 600;
  color: var(--text);
  font-size: 1rem;
}
.progress-hint {
  margin-top: 0.25rem;
  font-size: 0.9rem;
  color: #64748b;
}
.progress-tip {
  margin: 0.75rem 0 0;
  font-size: 0.82rem;
  color: #94a3b8;
}
h3 { color: var(--text); margin: 1rem 0 0.5rem; }
p, li { line-height: 1.6; color: #475569; }
.model-status { font-size: 13px; color: #64748b; margin-bottom: 0.5rem; }
.section-block { margin-top: 0.5rem; }
</style>
