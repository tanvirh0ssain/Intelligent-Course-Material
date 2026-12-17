<template>
  <div class="app-shell">
    <aside class="sidebar" :class="{ open: mobileOpen }">
      <div class="brand">
        <span class="brand-mark">CK</span>
        <div>
          <strong>Course Knowledge</strong>
          <small>Q&amp;A &amp; Retrieval Hub</small>
        </div>
      </div>

      <nav class="nav" aria-label="Main navigation">
        <template v-for="group in navGroups" :key="group.label">
          <p v-if="group.label" class="nav-label">{{ group.label }}</p>
          <RouterLink
            v-for="item in group.items"
            :key="item.to"
            :to="item.to"
            class="nav-link"
            active-class="active"
            @click="mobileOpen = false"
          >
            {{ item.label }}
          </RouterLink>
        </template>
      </nav>

      <div class="sidebar-footer">
        <p>Course materials, cited answers, and curated FAQs in one place.</p>
      </div>
    </aside>

    <div v-if="mobileOpen" class="sidebar-backdrop" @click="mobileOpen = false"></div>

    <div class="app-main">
      <header class="topbar">
        <div class="topbar-left">
          <button class="icon-button menu-button" type="button" aria-label="Toggle navigation" @click="mobileOpen = !mobileOpen">
            &#9776;
          </button>
          <div>
            <h1>{{ pageTitle }}</h1>
            <p class="topbar-subtitle">{{ roleLabel }} workspace</p>
          </div>
        </div>
        <div class="topbar-right">
          <span class="role-badge" :class="`role-${auth.role.toLowerCase()}`">{{ roleLabel }}</span>
          <span class="user-name">{{ auth.user?.fullName || auth.user?.username }}</span>
          <button class="button button-ghost button-small" type="button" @click="logout">Log out</button>
        </div>
      </header>

      <main class="page-content">
        <RouterView />
      </main>
    </div>

    <ToastHost />
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import ToastHost from '../components/ToastHost.vue'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const mobileOpen = ref(false)

const navGroups = computed(() => {
  const groups = [
    {
      label: '',
      items: [
        { label: 'Search', to: '/search' },
        { label: 'FAQs', to: '/faqs' },
        { label: 'My History', to: '/history' }
      ]
    }
  ]
  if (auth.canManage) {
    groups.push({
      label: 'Instructor',
      items: [
        { label: 'My Documents', to: '/instructor/documents' },
        { label: 'Manage FAQs', to: '/instructor/faqs' }
      ]
    })
  }
  if (auth.isAdmin) {
    groups.push({
      label: 'Administration',
      items: [
        { label: 'Categories', to: '/admin/categories' },
        { label: 'Repository', to: '/admin/documents' },
        { label: 'Users', to: '/admin/users' },
        { label: 'Analytics', to: '/admin/analytics' }
      ]
    })
  }
  return groups
})

const pageTitle = computed(() => route.meta.title || 'Course Knowledge Hub')

const roleLabel = computed(() => {
  if (auth.role === 'ADMIN') return 'Administrator'
  if (auth.role === 'INSTRUCTOR') return 'Instructor'
  return 'Student'
})

function logout() {
  auth.logout()
  router.push('/login')
}
</script>
