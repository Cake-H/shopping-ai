<template>
  <div v-loading="loading" class="dashboard">
    <el-row :gutter="15" class="stats-row">
      <el-col :xs="12" :sm="6" v-for="s in statCards" :key="s.label" class="stat-col">
        <el-card class="stat-card" shadow="never">
          <div class="stat-label">{{ s.label }}</div>
          <div class="stat-value">{{ s.value }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="19" class="chart-grid">
      <el-col
        v-for="chart in charts"
        :key="chart.id"
        :xs="24"
        :lg="12"
        class="chart-col"
      >
        <el-card class="chart-card" shadow="never">
          <template #header>
            <span class="chart-title">{{ chart.title }}</span>
          </template>
          <div :ref="(el) => setChartRef(chart.id, el)" class="chart-canvas" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
defineOptions({ name: 'AdminDashboard' })

import { ref, onMounted, onBeforeUnmount, onActivated, nextTick } from 'vue'
import * as echarts from 'echarts'
import { analyticsApi } from '@/api'
import { useWorkspaceCache } from '@/stores/workspaceCache'

const cache = useWorkspaceCache()
const loading = ref(false)
const statCards = ref([])
const charts = ref([])

const chartRefs = {}
const chartInstances = []

const COLORS = ['#3b82f6', '#60a5fa', '#2563eb', '#93c5fd', '#1d4ed8', '#bfdbfe']

onMounted(() => loadDashboard())
onActivated(async () => {
  if (charts.value.length) {
    await nextTick()
    renderCharts()
  }
})

async function loadDashboard() {
  if (cache.adminDashboard.loaded) {
    statCards.value = cache.adminDashboard.statCards
    charts.value = cache.adminDashboard.charts
    await nextTick()
    renderCharts()
    return
  }
  loading.value = true
  try {
    const [ov, cat, season, pay, gender] = await Promise.all([
      analyticsApi.overview(),
      analyticsApi.categoryChart(),
      analyticsApi.seasonChart(),
      analyticsApi.paymentChart(),
      analyticsApi.genderChart()
    ])
    const o = ov.data
    statCards.value = [
      { label: '购买记录', value: o.records },
      { label: '客户数', value: o.customers },
      { label: '商品数', value: o.products },
      { label: '总销售额', value: `$${o.revenue}` }
    ]
    charts.value = [
      { id: 'category', title: '品类销售额', type: 'bar', data: normalizeRows(cat.data) },
      { id: 'season', title: '季节销售额', type: 'line', data: normalizeRows(season.data) },
      { id: 'payment', title: '支付方式', type: 'pie', data: normalizeRows(pay.data) },
      { id: 'gender', title: '性别消费', type: 'pie-solid', data: normalizeRows(gender.data) }
    ]
    cache.adminDashboard.statCards = statCards.value
    cache.adminDashboard.charts = charts.value
    cache.adminDashboard.loaded = true
    await nextTick()
    renderCharts()
  } finally {
    loading.value = false
  }
}

onBeforeUnmount(() => {
  chartInstances.forEach((c) => c.dispose())
  window.removeEventListener('resize', handleResize)
})

function normalizeRows(rows) {
  return (rows || []).map((r) => ({
    label: r.label ?? r.LABEL ?? '—',
    metric_value: Number(r.metric_value ?? r.METRIC_VALUE ?? 0)
  }))
}

function setChartRef(id, el) {
  if (el) chartRefs[id] = el
}

function renderCharts() {
  chartInstances.forEach((c) => c.dispose())
  chartInstances.length = 0

  charts.value.forEach((chart) => {
    const el = chartRefs[chart.id]
    if (!el) return
    const instance = echarts.init(el)
    instance.setOption(buildOption(chart))
    chartInstances.push(instance)
  })

  window.addEventListener('resize', handleResize)
}

function handleResize() {
  chartInstances.forEach((c) => c.resize())
}

function buildOption(chart) {
  const labels = chart.data.map((r) => r.label)
  const values = chart.data.map((r) => r.metric_value)
  const tooltip = {
    trigger: chart.type.startsWith('pie') ? 'item' : 'axis',
    formatter: chart.type.startsWith('pie')
      ? '{b}<br/>销售额：${c}'
      : undefined,
    valueFormatter: chart.type.startsWith('pie') ? undefined : (v) => `$${v}`
  }

  if (chart.type === 'pie' || chart.type === 'pie-solid') {
    const isRing = chart.type === 'pie'
    return {
      color: COLORS,
      tooltip,
      legend: { bottom: 0, type: 'scroll' },
      series: [{
        type: 'pie',
        radius: isRing ? ['42%', '68%'] : '62%',
        center: ['50%', '46%'],
        itemStyle: { borderRadius: isRing ? 6 : 4, borderColor: '#fff', borderWidth: 2 },
        label: { formatter: '{b}\n${c}', fontSize: 11 },
        data: chart.data.map((r) => ({ name: r.label, value: r.metric_value }))
      }]
    }
  }

  if (chart.type === 'line') {
    return {
      color: COLORS,
      tooltip,
      grid: { left: 48, right: 24, top: 24, bottom: 40 },
      xAxis: {
        type: 'category',
        data: labels,
        axisLine: { lineStyle: { color: '#cbd5e1' } },
        axisLabel: { color: '#64748b' }
      },
      yAxis: {
        type: 'value',
        axisLine: { show: false },
        splitLine: { lineStyle: { color: '#f1f5f9' } },
        axisLabel: { color: '#64748b', formatter: '${value}' }
      },
      series: [{
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 8,
        lineStyle: { width: 3 },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(59, 130, 246, 0.35)' },
            { offset: 1, color: 'rgba(59, 130, 246, 0.02)' }
          ])
        },
        data: values
      }]
    }
  }

  return {
    color: COLORS,
    tooltip,
    grid: { left: 48, right: 24, top: 24, bottom: 48 },
    xAxis: {
      type: 'category',
      data: labels,
      axisLine: { lineStyle: { color: '#cbd5e1' } },
      axisLabel: { color: '#64748b', interval: 0, rotate: labels.length > 4 ? 20 : 0 }
    },
    yAxis: {
      type: 'value',
      axisLine: { show: false },
      splitLine: { lineStyle: { color: '#f1f5f9' } },
      axisLabel: { color: '#64748b', formatter: '${value}' }
    },
    series: [{
      type: 'bar',
      barWidth: '52%',
      itemStyle: { borderRadius: [6, 6, 0, 0] },
      data: values
    }]
  }
}
</script>

<style scoped>
.dashboard {
  padding-bottom: 1rem;
}
.stats-row {
  margin-bottom: 0.5rem;
}
.stat-col {
  margin-bottom: 15px;
}
.stat-card,
.chart-card {
  border-radius: 12px;
  border: 1px solid #e2e8f0;
  transition: box-shadow 0.28s ease, transform 0.28s ease;
}
.stat-card:hover,
.chart-card:hover {
  box-shadow: 0 14px 32px rgba(30, 64, 175, 0.14);
  transform: translateY(-3px);
}
.stat-label {
  font-size: 0.85rem;
  color: var(--text-muted);
}
.stat-value {
  font-size: 1.5rem;
  font-weight: 700;
  color: var(--text);
  margin-top: 0.25rem;
}
.chart-grid {
  margin-top: 0.5rem;
}
.chart-col {
  margin-bottom: 20px;
}
.chart-card :deep(.el-card__header) {
  padding: 14px 20px;
  border-bottom: 1px solid #f1f5f9;
}
.chart-title {
  font-weight: 600;
  color: var(--text);
}
.chart-card :deep(.el-card__body) {
  padding: 12px 16px 16px;
}
.chart-canvas {
  width: 100%;
  height: 300px;
}
</style>
