<template>
  <span class="status-badge" :class="`status-${statusClass}`">{{ statusLabel }}</span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  status: {
    type: String,
    default: ''
  }
})

const statusLabel = computed(() => {
  const value = String(props.status || 'UNKNOWN')
  return value.replaceAll('_', ' ').toLowerCase().replace(/\b\w/g, (char) => char.toUpperCase())
})

const statusClass = computed(() => {
  const value = String(props.status || '').toUpperCase()
  if (['READY', 'ACTIVE', 'SUCCESS'].includes(value)) return 'success'
  if (['PROCESSING', 'PENDING'].includes(value)) return 'warning'
  if (['FAILED', 'DISABLED', 'ARCHIVED'].includes(value)) return 'danger'
  return 'neutral'
})
</script>
