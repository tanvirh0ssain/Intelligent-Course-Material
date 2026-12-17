<template>
  <div class="auth-page">
    <div class="auth-hero">
      <div class="auth-brand">
        <span class="brand-mark large">CK</span>
        <div>
          <strong>Course Knowledge Hub</strong>
          <small>Intelligent Course Material Q&amp;A and Retrieval</small>
        </div>
      </div>
      <h1>Find the right passage, with the source attached.</h1>
      <p>
        Search course documents, get curated FAQ answers first, inspect highlighted passages, and keep a personal
        history of every question you ask.
      </p>
      <ul class="auth-points">
        <li>Text-based PDF, DOCX, TXT, and MD course materials</li>
        <li>FAQ-prioritized full-text search with document citations</li>
        <li>Role-based workspaces for students, instructors, and administrators</li>
      </ul>
    </div>

    <div class="auth-panel">
      <div class="card auth-card">
        <h2>Sign in</h2>
        <p class="muted">Use one of the demo accounts or your assigned credentials.</p>

        <form class="form-stack" @submit.prevent="submit">
          <label class="field">
            <span>Username</span>
            <input v-model.trim="form.username" type="text" autocomplete="username" placeholder="student01" required />
          </label>
          <label class="field">
            <span>Password</span>
            <input v-model="form.password" type="password" autocomplete="current-password" placeholder="Your password" required />
          </label>

          <div v-if="error" class="alert alert-error" role="alert">{{ error }}</div>

          <button class="button button-primary button-block" type="submit" :disabled="loading">
            {{ loading ? 'Signing in...' : 'Sign in' }}
          </button>
        </form>

        <div class="demo-accounts">
          <p class="demo-title">Demo accounts</p>
          <div class="demo-grid">
            <button v-for="account in demoAccounts" :key="account.username" type="button" class="demo-chip" @click="useDemo(account)">
              <strong>{{ account.label }}</strong>
              <span>{{ account.username }} / {{ account.password }}</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const form = reactive({ username: '', password: '' })
const loading = ref(false)
const error = ref('')

const demoAccounts = [
  { label: 'Student', username: 'student01', password: 'Student@123' },
  { label: 'Instructor', username: 'instructor01', password: 'Instructor@123' },
  { label: 'Administrator', username: 'admin01', password: 'Admin@123' }
]

function useDemo(account) {
  form.username = account.username
  form.password = account.password
  error.value = ''
}

async function submit() {
  if (!form.username || !form.password) {
    error.value = 'Username and password are required.'
    return
  }
  loading.value = true
  error.value = ''
  try {
    await auth.login(form.username, form.password)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    const target = redirect.startsWith('/') && !redirect.startsWith('//') ? redirect : '/search'
    router.push(target)
  } catch (err) {
    error.value = err.message || 'Sign in failed. Please try again.'
  } finally {
    loading.value = false
  }
}
</script>
