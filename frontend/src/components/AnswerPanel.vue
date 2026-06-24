<template>
  <div class="answer-panel">
    <h4 class="answer-title">分析结论</h4>
    <div class="answer-body">
      <div v-if="conclusionHtml" v-html="conclusionHtml" />

      <template v-if="showStructuredDetail">
        <div class="answer-section">【数据明细】</div>
        <el-table
          class="inline-detail-table"
          :data="detailRows"
          stripe
          border
        >
          <el-table-column label="" width="56" align="center">
            <template #default="{ $index }">{{ rankLabel($index) }}</template>
          </el-table-column>
          <el-table-column
            v-for="col in displayColumns"
            :key="col"
            :prop="col"
            :label="col"
            min-width="90"
            show-overflow-tooltip
          >
            <template #default="{ row }">
              <router-link
                v-if="linkableProduct(col, row)"
                :to="productDetailRoute(productIdFromRow(row), returnFrom)"
                class="product-link"
              >
                {{ formatDetailCell(col, row[col], consumer) }}
              </router-link>
              <span v-else>{{ formatDetailCell(col, row[col], consumer) }}</span>
            </template>
          </el-table-column>
        </el-table>
      </template>
      <div v-else-if="detailHtml" v-html="detailHtml" />

      <div v-if="analysisHtml" v-html="analysisHtml" />
    </div>

    <div v-if="rows?.length && !consumer" class="evidence">
      <h5>查询证据（{{ rows.length }} 行）</h5>
      <el-table :data="rows" size="small" stripe max-height="320" border>
        <el-table-column
          v-for="col in columns"
          :key="col"
          :prop="col"
          :label="col"
          min-width="100"
          show-overflow-tooltip
        />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { splitAnswerSections } from '@/utils/answerSections'
import { formatAnswer, formatDetailCell, rankLabel } from '@/utils/formatAnswer'
import { toDisplayColumns, toDisplayRows } from '@/utils/consumerColumns'
import { isProductNameColumn, productDetailRoute, productIdFromRow } from '@/utils/productLink'

const props = defineProps({
  answer: { type: String, default: '' },
  columns: { type: Array, default: () => [] },
  rows: { type: Array, default: () => [] },
  consumer: { type: Boolean, default: false },
  linkProducts: { type: Boolean, default: true },
  returnFrom: { type: String, default: 'qa' }
})

const fmtOpts = computed(() => ({ consumer: props.consumer }))

const sections = computed(() => splitAnswerSections(props.answer))

const displayColumns = computed(() => toDisplayColumns(props.columns, props.consumer))

const displayRows = computed(() => toDisplayRows(props.rows, props.columns, props.consumer))

function linkableProduct(col, row) {
  return props.linkProducts && isProductNameColumn(col) && productIdFromRow(row) != null
}

const conclusionHtml = computed(() => {
  const text = sections.value.conclusion
  return text ? formatAnswer(`【结论】\n${text}`, fmtOpts.value) : ''
})

const detailHtml = computed(() => {
  const text = sections.value.detailText
  if (!text) return ''
  return formatAnswer(text, fmtOpts.value)
})

const analysisHtml = computed(() => {
  const text = sections.value.analysis
  return text ? formatAnswer(`【简要分析】\n${text}`, fmtOpts.value) : ''
})

const showStructuredDetail = computed(() => {
  if (props.consumer) {
    return displayColumns.value.length > 0 && displayRows.value.length > 0
  }
  return sections.value.hasDetailMarker && props.columns?.length > 0 && props.rows?.length > 0
})

const detailRows = computed(() => displayRows.value.slice(0, 5))
</script>

<style scoped>
.answer-panel {
  margin-top: 1.5rem;
  padding-top: 1rem;
  border-top: 1px solid #e2e8f0;
}
.answer-title {
  margin: 0 0 0.75rem;
  color: var(--text);
  font-size: 1rem;
}
.answer-body {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  padding: 1rem 1.25rem;
  line-height: 1.75;
  color: #334155;
  font-size: 0.95rem;
}
.answer-body :deep(.answer-section) {
  font-weight: 700;
  color: var(--primary);
  margin: 0.75rem 0 0.35rem;
  font-size: 0.9rem;
}
.answer-body :deep(.answer-section:first-child) {
  margin-top: 0;
}
.answer-body :deep(.answer-table-wrap) {
  margin: 0.5rem 0 0.75rem;
  overflow-x: auto;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  background: #fff;
}
.answer-body :deep(.answer-table) {
  width: 100%;
  border-collapse: collapse;
  font-size: 0.875rem;
  line-height: 1.5;
}
.answer-body :deep(.answer-table th) {
  background: #e2e8f0;
  color: #475569;
  font-weight: 600;
  text-align: left;
  padding: 0.5rem 0.75rem;
  white-space: nowrap;
  border-bottom: 1px solid #cbd5e1;
}
.answer-body :deep(.answer-table td) {
  padding: 0.45rem 0.75rem;
  border-bottom: 1px solid #f1f5f9;
  vertical-align: middle;
}
.answer-body :deep(.answer-table tr:last-child td) {
  border-bottom: none;
}
.answer-body :deep(.answer-table tbody tr:nth-child(even)) {
  background: #f8fafc;
}
.answer-body :deep(.answer-table .rank-cell) {
  white-space: nowrap;
  font-size: 0.95rem;
}
.answer-body :deep(.answer-item) {
  padding: 0.35rem 0 0.35rem 0.75rem;
  border-left: 3px solid var(--primary-light);
  margin: 0.35rem 0;
  background: #fff;
  border-radius: 0 6px 6px 0;
}
.answer-body :deep(.answer-para) {
  margin: 0.35rem 0;
}
.answer-body :deep(strong) {
  color: var(--text);
  font-weight: 600;
}
.inline-detail-table {
  margin: 0.35rem 0 0.75rem;
  width: 100%;
  /* 表格字号：改这一处即可，如 0.875rem / 0.9375rem / 1rem */
  --qa-table-font: 0.9375rem;
  font-size: var(--qa-table-font);
}
.inline-detail-table :deep(.el-table__header th.el-table__cell) {
  font-size: var(--qa-table-font);
  padding: 10px 0;
}
.inline-detail-table :deep(.el-table__body td.el-table__cell) {
  font-size: var(--qa-table-font);
  padding: 10px 0;
}
.inline-detail-table :deep(.cell) {
  font-size: var(--qa-table-font);
  line-height: 1.55;
}
.product-link {
  color: var(--primary);
  font-weight: 500;
  font-size: var(--qa-table-font);
  text-decoration: none;
}
.product-link:hover {
  text-decoration: underline;
}
.evidence {
  margin-top: 1.25rem;
}
.evidence h5 {
  margin: 0 0 0.5rem;
  font-size: 0.9rem;
  color: var(--text-muted);
  font-weight: 600;
}
</style>
