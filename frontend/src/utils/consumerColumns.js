/** 用户端需隐藏的经营数据列 */
const REVENUE_COLUMN_PATTERN = /销售额|客单价|^金额$|^metric_value$|revenue/i

/** 仅用于前端跳转，不在表格中展示 */
export const INTERNAL_COLUMNS = ['商品ID', 'product_id', 'productId']

export function isRevenueColumn(name) {
  return REVENUE_COLUMN_PATTERN.test(String(name || ''))
}

export function isInternalColumn(name) {
  return INTERNAL_COLUMNS.includes(name)
}

/** 过滤内部列与销售额列，订单数 → 已售 */
export function toConsumerColumns(columns) {
  return (columns || [])
    .filter((c) => !isRevenueColumn(c) && !isInternalColumn(c))
    .map((c) => (c === '订单数' ? '已售' : c))
}

export function toDisplayColumns(columns, consumer = false) {
  const base = (columns || []).filter((c) => !isInternalColumn(c))
  return consumer ? toConsumerColumns(base) : base
}

export function toConsumerRows(rows, columns) {
  const displayCols = toConsumerColumns(columns)
  return (rows || []).map((row) => {
    const mapped = {}
    for (const col of displayCols) {
      const src = col === '已售' ? (row['订单数'] != null ? '订单数' : col) : col
      mapped[col] = row[src] ?? row[col]
    }
    const id = row['商品ID'] ?? row.productId ?? row.product_id
    if (id != null) mapped['商品ID'] = id
    return mapped
  })
}

export function toDisplayRows(rows, columns, consumer = false) {
  if (consumer) return toConsumerRows(rows, columns)
  return (rows || []).map((row) => {
    const mapped = { ...row }
    const id = row['商品ID'] ?? row.productId ?? row.product_id
    if (id != null) mapped['商品ID'] = id
    return mapped
  })
}
