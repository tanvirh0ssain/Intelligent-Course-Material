<template>
  <div class="standalone-message">
    <div class="card message-card">
      <span class="message-code">404</span>
      <h2>Page not found</h2>
      <p>The page you requested does not exist. Use the link below to return to the application.</p>
      <RouterLink to="/search" class="button button-primary">Go to Search</RouterLink>
    </div>
  </div>
</template>

<script setup>
import { RouterLink } from 'vue-router'
</script>
