<template>
  <section class="page-section">
    <div class="card filter-card">
      <form class="filter-row" @submit.prevent="applyFilters">
        <label class="field">
          <span>Category</span>
          <select v-model="categoryId">
            <option value="">All categories</option>
            <option v-for="category in categories" :key="category.id" :value="String(category.id)">
              {{ category.code }} - {{ category.name }}
            </option>
          </select>
        </label>
        <label class="field grow">
          <span>Search questions and answers</span>
          <input v-model.trim="keyword" type="text" placeholder="e.g. midterm, thesis, thread" />
        </label>
        <button class="button button-primary" type="submit" :disabled="loading">Filter</button>
        <button class="button button-ghost" type="button" @click="clearFilters">Clear</button>
      </form>
    </div>

    <div v-if="error" class="alert alert-error">{{ error }}</div>

    <div v-if="loading" class="card loading-card">Loading active FAQs...</div>

    <template v-else-if="faqs.length">
      <div class="section-heading">
        <h2>Active FAQs</h2>
        <p>{{ totalElements }} standard answer{{ totalElements === 1 ? '' : 's' }} available.</p>
      </div>
      <div class="faq-list">
        <article v-for="faq in faqs" :key="faq.id" class="card faq-browser-card">
          <button class="faq-question-button" type="button" @click="toggle(faq.id)">
            <span class="faq-question">{{ faq.question }}</span>
            <span class="faq-question-meta">
              <span class="badge badge-neutral">{{ faq.categoryName }}</span>
              <span class="badge badge-outline">Priority {{ faq.priority }}</span>
              <span class="chevron">{{ openId === faq.id ? '−' : '+' }}</span>
            </span>
          </button>
          <div v-if="openId === faq.id" class="faq-answer">
            <p class="answer-text">{{ faq.answer }}</p>
            <p class="citation-line">Source: FAQ #{{ faq.id }} · Standard FAQ answer</p>
          </div>
        </article>
      </div>
      <PaginationBar :page="page" :total-pages="totalPages" :total-elements="totalElements" @change="loadPage" />
    </template>

    <EmptyState
      v-else
      title="No active FAQs found"
      message="Try clearing the filters, or ask the question on the Search page."
      mark="?"
    >
      <button class="button button-ghost" type="button" @click="clearFilters">Clear filters</button>
      <RouterLink to="/search" class="button button-primary">Go to Search</RouterLink>
    </EmptyState>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { listCategories } from '../api/categories'
import { listPublicFaqs } from '../api/faqs'
import EmptyState from '../components/EmptyState.vue'
import PaginationBar from '../components/PaginationBar.vue'

const categories = ref([])
const categoryId = ref('')
const keyword = ref('')
const faqs = ref([])
const page = ref(0)
const totalPages = ref(0)
const totalElements = ref(0)
const size = 20
const loading = ref(false)
const error = ref('')
const openId = ref(null)

onMounted(async () => {
  try {
    categories.value = await listCategories()
  } catch {
    // The FAQ list can still load without category metadata.
  }
  await load(0)
})

async function load(targetPage = page.value) {
  loading.value = true
  error.value = ''
  try {
    const params = { page: targetPage, size }
    if (categoryId.value) params.categoryId = Number(categoryId.value)
    if (keyword.value) params.keyword = keyword.value
    const data = await listPublicFaqs(params)
    faqs.value = data.content
    page.value = data.page
    totalPages.value = data.totalPages
    totalElements.value = data.totalElements
    if (!data.content.some((faq) => faq.id === openId.value)) {
      openId.value = data.content[0]?.id ?? null
    }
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
  categoryId.value = ''
  keyword.value = ''
  load(0)
}

function loadPage(targetPage) {
  load(targetPage)
}

function toggle(id) {
  openId.value = openId.value === id ? null : id
}
</script>
