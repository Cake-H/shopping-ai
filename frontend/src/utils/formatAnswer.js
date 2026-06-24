import { isRevenueColumn } from './consumerColumns'

/**
 * 将问答文本格式化为可读的 HTML（保留 emoji，仅允许安全标签，防 XSS）。
 * 识别「表头：… | …」+ 管道符数据行，渲染为对齐的 HTML 表格。
 */
export function formatAnswer(text, options = {}) {
  const { consumer = false } = options
  if (!text) return ''

  let raw = String(text)
    .replace(/\r\n/g, '\n')
    .replace(/\\n/g, '\n')
    .replace(/：[ \t]*-[ \t]/g, '：\n')
    .replace(/[ \t]+-[ \t]+(?=第?\d)/g, '\n')
    .replace(/[ \t]+(?=\d+\.\s)/g, '\n')
    .replace(/[ \t]+(?=[🥇🥈🥉])/g, '\n')

  const lines = raw.split('\n').map((l) => l.trim()).filter(Boolean)
  if (!lines.length) return ''

  const output = []
  let i = 0
  while (i < lines.length) {
    const line = lines[i]
    if (isTableHeaderLine(line)) {
      let headers = extractHeaders(line)
      const rows = []
      i++
      while (i < lines.length && isTableDataRow(lines[i])) {
        rows.push(extractCells(lines[i]))
        i++
      }
      if (consumer) {
        const filtered = filterConsumerTable(headers, rows)
        headers = filtered.headers
        if (headers.length) {
          output.push(renderAnswerTable(headers, filtered.rows))
        }
      } else {
        output.push(renderAnswerTable(headers, rows))
      }
      continue
    }
    output.push(formatSingleLine(line))
    i++
  }
  return output.join('')
}

function filterConsumerTable(headers, rows) {
  const keepIndexes = headers
    .map((h, idx) => ({ h, idx }))
    .filter(({ h }) => !isRevenueColumn(h))
    .map(({ h, idx }) => ({
      idx,
      label: h === '订单数' ? '已售' : h
    }))
  return {
    headers: keepIndexes.map((k) => k.label),
    rows: rows.map((row) => keepIndexes.map((k) => row[k.idx] ?? ''))
  }
}

function isTableHeaderLine(line) {
  return /^表头[：:]/.test(line)
}

function isTableDataRow(line) {
  if (/^【.+】$/.test(line)) return false
  if (isTableHeaderLine(line)) return false
  return line.includes('|')
}

function extractHeaders(line) {
  return line.replace(/^表头[：:]\s*/, '').split('|').map((c) => c.trim()).filter(Boolean)
}

function extractCells(line) {
  return line.split('|').map((c) => c.trim())
}

function renderAnswerTable(headers, rows) {
  const thead = headers.map((h) => `<th>${escapeHtml(h)}</th>`).join('')
  const tbody = rows
    .map((row) => {
      const cells = row
        .map((c, idx) => `<td${idx === 0 ? ' class="rank-cell"' : ''}>${escapeHtml(c)}</td>`)
        .join('')
      return `<tr>${cells}</tr>`
    })
    .join('')
  return `<div class="answer-table-wrap"><table class="answer-table"><thead><tr>${thead}</tr></thead><tbody>${tbody}</tbody></table></div>`
}

function formatSingleLine(line) {
  const html = inlineFormat(line)
  if (/^【.+】$/.test(line)) {
    return `<div class="answer-section">${html}</div>`
  }
  if (/^(\d+[\.、．]|[•\-]\s|第[一二三四五六七八九十\d]+名|[🥇🥈🥉])/.test(line)) {
    return `<div class="answer-item">${html}</div>`
  }
  return `<p class="answer-para">${html}</p>`
}

function inlineFormat(line) {
  const parts = line.split(/(\*\*.+?\*\*)/g)
  return parts
    .map((part) => {
      if (part.startsWith('**') && part.endsWith('**')) {
        return `<strong>${escapeHtml(part.slice(2, -2))}</strong>`
      }
      return escapeHtml(part)
    })
    .join('')
}

function escapeHtml(str) {
  return str
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

/** 明细表格单元格展示格式 */
export function formatDetailCell(column, value, consumer = false) {
  if (value == null || value === '') return '—'
  if (consumer) {
    if (column === '已售') return `${value}件`
    return String(value)
  }
  if (['销售额', '金额', 'metric_value'].includes(column)) return `$${value}`
  if (column === '订单数') return `${value}笔`
  return String(value)
}

export function rankLabel(index) {
  return ['🥇', '🥈', '🥉'][index] ?? `${index + 1}.`
}
