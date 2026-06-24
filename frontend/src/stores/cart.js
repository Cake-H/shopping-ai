import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useCartStore = defineStore('cart', () => {
  const items = ref([])

  const totalCount = computed(() => items.value.reduce((s, i) => s + i.quantity, 0))
  const totalAmount = computed(() =>
    items.value.reduce((s, i) => s + i.quantity * Number(i.price || 0), 0)
  )

  function add(product, quantity = 1) {
    const existing = items.value.find((i) => i.productId === product.productId)
    if (existing) {
      existing.quantity += quantity
    } else {
      items.value.push({
        productId: product.productId,
        itemName: product.itemName,
        category: product.category,
        price: product.price,
        quantity
      })
    }
  }

  function updateQty(productId, quantity) {
    const item = items.value.find((i) => i.productId === productId)
    if (item) item.quantity = Math.max(1, quantity)
  }

  function remove(productId) {
    items.value = items.value.filter((i) => i.productId !== productId)
  }

  function clear() {
    items.value = []
  }

  return { items, totalCount, totalAmount, add, updateQty, remove, clear }
})
