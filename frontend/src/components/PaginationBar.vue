<template>
  <div v-if="totalPages > 1 || totalElements > 0" class="pagination">
    <span class="pagination-summary">{{ totalElements }} result{{ totalElements === 1 ? '' : 's' }}</span>
    <div class="pagination-controls">
      <button class="button button-small button-ghost" type="button" :disabled="page <= 0" @click="$emit('change', page - 1)">
        Previous
      </button>
      <span class="pagination-page">Page {{ totalPages === 0 ? 0 : page + 1 }} of {{ totalPages }}</span>
      <button
        class="button button-small button-ghost"
        type="button"
        :disabled="page + 1 >= totalPages"
        @click="$emit('change', page + 1)"
      >
        Next
      </button>
    </div>
  </div>
</template>

<script setup>
defineProps({
  page: { type: Number, default: 0 },
  totalPages: { type: Number, default: 0 },
  totalElements: { type: Number, default: 0 }
})
defineEmits(['change'])
</script>
