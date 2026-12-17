<template>
  <div class="toast-host" aria-live="polite">
    <div v-for="item in toast.items" :key="item.id" class="toast" :class="`toast-${item.type}`">
      <span>{{ item.message }}</span>
      <button type="button" class="toast-close" aria-label="Dismiss notification" @click="toast.remove(item.id)">
        &times;
      </button>
    </div>
  </div>
</template>

<script setup>
import { useToastStore } from '../stores/toast'

const toast = useToastStore()
</script>
