export const PRODUCT_NAME_COLUMNS = ['商品', '商品名称']

export function isProductNameColumn(column) {
  return PRODUCT_NAME_COLUMNS.includes(column)
}

export function productIdFromRow(row) {
  const id = row?.['商品ID'] ?? row?.productId ?? row?.product_id
  if (id == null || id === '') return null
  const num = Number(id)
  return Number.isFinite(num) ? num : null
}

export function productDetailRoute(productId, from = 'qa') {
  return {
    name: 'product-detail',
    params: { id: String(productId) },
    query: { from }
  }
}

/** 商品详情页返回来源 → 路由路径 */
export const RETURN_FROM_ROUTES = {
  qa: '/qa',
  'admin-qa': '/admin/qa'
}
