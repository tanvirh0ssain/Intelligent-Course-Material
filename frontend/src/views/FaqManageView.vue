<template>
  <section class="page-section">
    <div class="page-actions">
      <p class="muted">Maintain standard answers that are prioritized during search.</p>
      <button class="button button-primary" type="button" @click="openCreate">New FAQ</button>
    </div>

    <div class="card filter-card">
      <form class="filter-row" @submit.prevent="applyFilters">
        <label class="field">
          <span>Category</span>
          <select v-model="filters.categoryId">
            <option value="">All categories</option>
            <option v-for="category in categories" :key="category.id" :value="String(category.id)">
              {{ category.code }} - {{ category.name }}
            </option>
          </select>
        </label>
        <label class="field">
          <span>Status</span>
          <select v-model="filters.status">
            <option value="">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="ARCHIVED">Archived</option>
          </select>
        </label>
        <label class="field grow">
          <span>Search</span>
          <input v-model.trim="filters.keyword" type="text" placeholder="Question or answer text" />
        </label>
        <button class="button button-primary" type="submit">Filter</button>
        <button class="button button-ghost" type="button" @click="clearFilters">Clear</button>
      </form>
    </div>

    <div v-if="error" class="alert alert-error">{{ error }}</div>

    <div v-if="loading && !faqs.length" class="card loading-card">Loading FAQs...</div>

    <template v-else-if="faqs.length">
      <div class="manage-faq-list">
        <article v-for="faq in faqs" :key="faq.id" class="card manage-faq-card">
          <div class="manage-faq-main">
            <div class="card-topline">
              <StatusBadge :status="faq.status" />
              <span class="badge badge-neutral">{{ faq.categoryName }}</span>
              <span class="badge badge-outline">Priority {{ faq.priority }}</span>
              <span class="muted">by {{ faq.createdByName }}</span>
            </div>
            <h3>{{ faq.question }}</h3>
            <p class="faq-answer-preview">{{ faq.answer }}</p>
            <p class="citation-line">Updated {{ formatDate(faq.updatedAt) }}</p>
          </div>
          <div class="manage-faq-actions">
            <button class="button button-small button-ghost" type="button" @click="openEdit(faq)">Edit</button>
            <button
              class="button button-small"
              :class="faq.status === 'ACTIVE' ? 'button-danger-ghost' : 'button-primary-ghost'"
              type="button"
              :disabled="busyId === faq.id"
              @click="toggleStatus(faq)"
            >
              {{ faq.status === 'ACTIVE' ? 'Archive' : 'Restore' }}
            </button>
          </div>
        </article>
      </div>
      <PaginationBar :page="page" :total-pages="totalPages" :total-elements="totalElements" @change="load" />
    </template>

    <EmptyState
      v-else-if="!loading"
      title="No FAQs found"
      message="Create a standard answer so it can be prioritized in student searches."
      mark="+"
    >
      <button class="button button-primary" type="button" @click="openCreate">Create your first FAQ</button>
    </EmptyState>

    <BaseModal :open="showEditor" :title="editingId ? 'Edit FAQ' : 'New FAQ'" wide @close="closeEditor">
      <form class="form-stack" @submit.prevent="save">
        <label class="field">
          <span>Question *</span>
          <input v-model.trim="form.question" type="text" maxlength="500" placeholder="What is the difference between ...?" />
        </label>
        <div class="form-grid-2">
          <label class="field">
            <span>Category</span>
            <select v-model="form.categoryId">
              <option value="">General (all courses)</option>
              <option v-for="category in categories" :key="category.id" :value="String(category.id)">
                {{ category.code }} - {{ category.name }}
              </option>
            </select>
          </label>
          <label class="field">
            <span>Priority</span>
            <input v-model.number="form.priority" type="number" min="-100000" max="100000" />
            <small class="field-hint">Higher numbers rank first when FAQ scores tie.</small>
          </label>
        </div>
        <label class="field">
          <span>Answer *</span>
          <textarea v-model.trim="form.answer" rows="7" maxlength="5000" placeholder="Standard answer shown to students"></textarea>
        </label>
        <div v-if="formError" class="alert alert-error">{{ formError }}</div>
        <div class="modal-actions">
          <button class="button button-ghost" type="button" :disabled="saving" @click="closeEditor">Cancel</button>
          <button class="button button-primary" type="submit" :disabled="saving">
            {{ saving ? 'Saving...' : 'Save FAQ' }}
          </button>
        </div>
      </form>
    </BaseModal>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { listCategories } from '../api/categories'
import { createFaq, listManageFaqs, updateFaq, updateFaqStatus } from '../api/faqs'
import { useToastStore } from '../stores/toast'
import BaseModal from '../components/BaseModal.vue'
import EmptyState from '../components/EmptyState.vue'
import PaginationBar from '../components/PaginationBar.vue'
import StatusBadge from '../components/StatusBadge.vue'

const toast = useToastStore()

const categories = ref([])
const faqs = ref([])
const page = ref(0)
const totalPages = ref(0)
const totalElements = ref(0)
const size = 10
const loading = ref(false)
const error = ref('')
const busyId = ref(null)

const filters = reactive({ categoryId: '', status: '', keyword: '' })

const showEditor = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formError = ref('')
const form = reactive({ question: '', answer: '', categoryId: '', priority: 0 })

onMounted(async () => {
  try {
    categories.value = await listCategories()
  } catch {
    // Form/list still work without category options.
  }
  await load(0)
})

async function load(targetPage = page.value) {
  loading.value = true
  error.value = ''
  try {
    const params = { page: targetPage, size }
    if (filters.categoryId) params.categoryId = Number(filters.categoryId)
    if (filters.status) params.status = filters.status
    if (filters.keyword) params.keyword = filters.keyword
    const data = await listManageFaqs(params)
    faqs.value = data.content
    page.value = data.page
    totalPages.value = data.totalPages
    totalElements.value = data.totalElements
  } catch (err) {
    error.value = err.message || 'Could not load FAQs.'
  } finally {
    loading.value = false
  }
}

function applyFilters() {
  load(0)
}

function clearFilters() {
  filters.categoryId = ''
  filters.status = ''
  filters.keyword = ''
  load(0)
}

function resetForm() {
  form.question = ''
  form.answer = ''
  form.categoryId = ''
  form.priority = 0
  formError.value = ''
}

function openCreate() {
  editingId.value = null
  resetForm()
  showEditor.value = true
}

function openEdit(faq) {
  editingId.value = faq.id
  form.question = faq.question
  form.answer = faq.answer
  form.categoryId = faq.categoryId ? String(faq.categoryId) : ''
  form.priority = faq.priority
  formError.value = ''
  showEditor.value = true
}

function closeEditor() {
  if (saving.value) return
  showEditor.value = false
}

async function save() {
  formError.value = ''
  if (!form.question.trim() || !form.answer.trim()) {
    formError.value = 'Question and answer are required.'
    return
  }
  saving.value = true
  try {
    const payload = {
      question: form.question,
      answer: form.answer,
      categoryId: form.categoryId ? Number(form.categoryId) : null,
      priority: Number.isFinite(Number(form.priority)) ? Number(form.priority) : 0
    }
    if (editingId.value) {
      await updateFaq(editingId.value, payload)
      toast.success('FAQ updated.')
    } else {
      await createFaq(payload)
      toast.success('FAQ created and active.')
    }
    showEditor.value = false
    await load(editingId.value ? page.value : 0)
  } catch (err) {
    formError.value = err.message || 'Could not save FAQ.'
  } finally {
    saving.value = false
  }
}

async function toggleStatus(faq) {
  const next = faq.status === 'ACTIVE' ? 'ARCHIVED' : 'ACTIVE'
  const verb = next === 'ARCHIVED' ? 'Archive' : 'Restore'
  if (!window.confirm(`${verb} this FAQ?`)) return
  busyId.value = faq.id
  try {
    await updateFaqStatus(faq.id, next)
    toast.success(next === 'ARCHIVED' ? 'FAQ archived.' : 'FAQ restored.')
    await load(page.value)
  } catch (err) {
    toast.error(err.message || 'Could not update FAQ status.')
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
