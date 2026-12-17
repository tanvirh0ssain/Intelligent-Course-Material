<template>
  <section class="page-section">
    <div class="section-heading">
      <h2>Your previous questions</h2>
      <p>Each entry keeps the retrieved source snapshots, even if a document is later removed.</p>
    </div>

    <div v-if="error" class="alert alert-error">{{ error }}</div>

    <div v-if="loading && !logs.length" class="card loading-card">Loading query history...</div>

    <template v-else-if="logs.length">
      <div class="history-list">
        <article v-for="log in logs" :key="log.id" class="card history-card">
          <div class="history-head">
            <div>
              <div class="history-meta">
                <span class="muted">{{ formatDate(log.createdAt) }}</span>
                <span class="badge badge-neutral">{{ modeLabel(log.mode) }}</span>
                <span class="badge badge-outline">{{ log.resultCount }} result{{ log.resultCount === 1 ? '' : 's' }}</span>
                <span class="muted">{{ log.latencyMs }} ms</span>
              </div>
              <h3 class="history-query">{{ log.queryText }}</h3>
            </div>
            <button class="button button-small button-ghost" type="button" @click="toggle(log.id)">
              {{ expandedId === log.id ? 'Hide sources' : 'View sources' }}
            </button>
          </div>

          <div v-if="expandedId === log.id" class="history-sources">
            <div v-if="!log.sources.length" class="muted">No relevant sources were found for this query.</div>
            <div v-for="source in log.sources" :key="`${log.id}-${source.rankNo}`" class="source-row">
              <div class="source-index">{{ source.rankNo }}</div>
              <div class="source-body">
                <div class="source-title">
                  <span class="badge" :class="source.sourceType === 'FAQ' ? 'badge-accent' : 'badge-neutral'">
                    {{ source.sourceType }}
                  </span>
                  <strong>{{ source.title }}</strong>
                  <span class="muted">{{ source.locator }}</span>
                </div>
                <p class="source-snippet">{{ source.snippet }}</p>
              </div>
            </div>
          </div>
        </article>
      </div>
      <PaginationBar :page="page" :total-pages="totalPages" :total-elements="totalElements" @change="load" />
    </template>

    <EmptyState
      v-else-if="!loading"
      title="No query history yet"
      message="Ask a question on the Search page and it will appear here with its citations."
      mark="?"
    >
      <RouterLink to="/search" class="button button-primary">Go to Search</RouterLink>
    </EmptyState>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { getHistory } from '../api/qa'
import EmptyState from '../components/EmptyState.vue'
import PaginationBar from '../components/PaginationBar.vue'

const logs = ref([])
const page = ref(0)
const totalPages = ref(0)
const totalElements = ref(0)
const size = 10
const loading = ref(false)
const error = ref('')
const expandedId = ref(null)

onMounted(() => load(0))

async function load(targetPage) {
  loading.value = true
  error.value = ''
  try {
    const data = await getHistory({ page: targetPage, size })
    logs.value = data.content
    page.value = data.page
    totalPages.value = data.totalPages
    totalElements.value = data.totalElements
  } catch (err) {
    error.value = err.message || 'Could not load query history.'
  } finally {
    loading.value = false
  }
}

function toggle(id) {
  expandedId.value = expandedId.value === id ? null : id
}

function modeLabel(mode) {
  const labels = {
    FAQ: 'FAQ',
    FULLTEXT: 'Full-text',
    HYBRID: 'FAQ + passages',
    LLM: 'AI summary'
  }
  return labels[mode] || mode
}

function formatDate(value) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString(undefined, {
    year: 'numeric',
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}
</script>
