<template>
  <Teleport to="body">
    <div v-if="open" class="modal-overlay" role="dialog" aria-modal="true" :aria-label="title" @click.self="close">
      <div class="modal-card" :class="{ 'modal-wide': wide }">
        <div class="modal-header">
          <h2>{{ title }}</h2>
          <button type="button" class="icon-button" aria-label="Close dialog" @click="close">&times;</button>
        </div>
        <div class="modal-body">
          <slot />
        </div>
        <div v-if="$slots.footer" class="modal-footer">
          <slot name="footer" />
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
defineProps({
  open: { type: Boolean, default: false },
  title: { type: String, default: '' },
  wide: { type: Boolean, default: false }
})
const emit = defineEmits(['close'])
function close() {
  emit('close')
}
</script>
