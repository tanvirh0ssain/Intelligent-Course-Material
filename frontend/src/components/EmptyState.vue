<template>
  <div class="empty-state">
    <div class="empty-mark" aria-hidden="true">{{ mark }}</div>
    <h3>{{ title }}</h3>
    <p>{{ message }}</p>
    <div v-if="$slots.default" class="empty-actions">
      <slot />
    </div>
  </div>
</template>

<script setup>
defineProps({
  title: { type: String, required: true },
  message: { type: String, default: '' },
  mark: { type: String, default: 'i' }
})
</script>
