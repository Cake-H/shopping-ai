<template>
  <shop-qa :consumer="false" return-from="admin-qa" />
</template>

<script setup>
defineOptions({ name: 'AdminQa' })

import ShopQa from '@/views/shop/Qa.vue'
</script>
