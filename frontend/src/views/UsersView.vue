<template>
  <section class="page-section">
    <div class="section-heading">
      <h2>Accounts and permissions</h2>
      <p>Change roles and enable or disable accounts. You cannot demote or disable yourself, and at least one active administrator must remain.</p>
    </div>

    <div class="card filter-card">
      <form class="filter-row" @submit.prevent="applyFilters">
        <label class="field">
          <span>Role</span>
          <select v-model="filters.role">
            <option value="">All roles</option>
            <option value="STUDENT">Student</option>
            <option value="INSTRUCTOR">Instructor</option>
            <option value="ADMIN">Administrator</option>
          </select>
        </label>
        <label class="field">
          <span>Status</span>
          <select v-model="filters.status">
            <option value="">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="DISABLED">Disabled</option>
          </select>
        </label>
        <label class="field grow">
          <span>Search</span>
          <input v-model.trim="filters.keyword" type="text" placeholder="Username, full name, or email" />
        </label>
        <button class="button button-primary" type="submit">Filter</button>
        <button class="button button-ghost" type="button" @click="clearFilters">Clear</button>
      </form>
    </div>

    <div v-if="error" class="alert alert-error">{{ error }}</div>

    <div class="card table-card">
      <div v-if="loading && !users.length" class="loading-card">Loading users...</div>
      <div v-else-if="users.length" class="table-scroll">
        <table class="data-table">
          <thead>
            <tr>
              <th>ID</th>
              <th>Username</th>
              <th>Full name</th>
              <th>Email</th>
              <th>Role</th>
              <th>Status</th>
              <th>Created</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="user in users" :key="user.id">
              <td>{{ user.id }}</td>
              <td><strong>{{ user.username }}</strong><span v-if="user.id === auth.user?.id" class="badge badge-neutral you-badge">You</span></td>
              <td>{{ user.fullName }}</td>
              <td>{{ user.email }}</td>
              <td>
                <select
                  class="inline-select"
                  :value="user.role"
                  :disabled="user.id === auth.user?.id || busyId === user.id"
                  aria-label="Change role"
                  @change="changeRole(user, $event)"
                >
                  <option value="STUDENT">Student</option>
                  <option value="INSTRUCTOR">Instructor</option>
                  <option value="ADMIN">Administrator</option>
                </select>
              </td>
              <td><StatusBadge :status="user.status" /></td>
              <td>{{ formatDate(user.createdAt) }}</td>
              <td>
                <button
                  class="button button-small"
                  :class="user.status === 'ACTIVE' ? 'button-danger-ghost' : 'button-primary-ghost'"
                  type="button"
                  :disabled="user.id === auth.user?.id || busyId === user.id"
                  @click="toggleStatus(user)"
                >
                  {{ user.status === 'ACTIVE' ? 'Disable' : 'Enable' }}
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <EmptyState v-else title="No users found" message="Try clearing the filters." mark="?">
        <button class="button button-ghost" type="button" @click="clearFilters">Clear filters</button>
      </EmptyState>
      <PaginationBar
        v-if="users.length"
        :page="page"
        :total-pages="totalPages"
        :total-elements="totalElements"
        @change="load"
      />
    </div>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { listUsers, updateUserRole, updateUserStatus } from '../api/admin'
import { useAuthStore } from '../stores/auth'
import { useToastStore } from '../stores/toast'
import EmptyState from '../components/EmptyState.vue'
import PaginationBar from '../components/PaginationBar.vue'
import StatusBadge from '../components/StatusBadge.vue'

const auth = useAuthStore()
const toast = useToastStore()

const users = ref([])
const page = ref(0)
const totalPages = ref(0)
const totalElements = ref(0)
const size = 10
const loading = ref(false)
const error = ref('')
const busyId = ref(null)
const filters = reactive({ role: '', status: '', keyword: '' })

onMounted(() => load(0))

async function load(targetPage = page.value) {
  loading.value = true
  error.value = ''
  try {
    const params = { page: targetPage, size }
    if (filters.role) params.role = filters.role
    if (filters.status) params.status = filters.status
    if (filters.keyword) params.keyword = filters.keyword
    const data = await listUsers(params)
    users.value = data.content
    page.value = data.page
    totalPages.value = data.totalPages
    totalElements.value = data.totalElements
  } catch (err) {
    error.value = err.message || 'Could not load users.'
  } finally {
    loading.value = false
  }
}

function applyFilters() {
  load(0)
}

function clearFilters() {
  filters.role = ''
  filters.status = ''
  filters.keyword = ''
  load(0)
}

async function changeRole(user, event) {
  const newRole = event.target.value
  if (newRole === user.role) return
  if (!window.confirm(`Change ${user.username}'s role from ${user.role} to ${newRole}?`)) {
    event.target.value = user.role
    return
  }
  busyId.value = user.id
  try {
    await updateUserRole(user.id, newRole)
    toast.success(`Role updated for ${user.username}.`)
    await load(page.value)
  } catch (err) {
    toast.error(err.message || 'Could not update role.')
    event.target.value = user.role
  } finally {
    busyId.value = null
  }
}

async function toggleStatus(user) {
  const next = user.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  const verb = next === 'DISABLED' ? 'Disable' : 'Enable'
  if (!window.confirm(`${verb} account ${user.username}?`)) return
  busyId.value = user.id
  try {
    await updateUserStatus(user.id, next)
    toast.success(`${user.username} is now ${next.toLowerCase()}.`)
    await load(page.value)
  } catch (err) {
    toast.error(err.message || 'Could not update account status.')
  } finally {
    busyId.value = null
  }
}

function formatDate(value) {
  if (!value) return '-'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString()
}
</script>
