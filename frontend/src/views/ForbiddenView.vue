<template>
  <section class="page-section">
    <div class="card message-card">
      <span class="message-code">403</span>
      <h2>Access denied</h2>
      <p>Your account does not have permission to open this page. The backend also enforces this rule, so direct API access is blocked too.</p>
      <RouterLink to="/search" class="button button-primary">Back to Search</RouterLink>
    </div>
  </section>
</template>

<script setup>
import { RouterLink } from 'vue-router'
</script>
