<template>
  <section class="page-section">
    <div class="card search-card">
      <form class="search-form" @submit.prevent="submit">
        <label class="field grow">
          <span>Ask a question or enter keywords</span>
          <input
            v-model="query"
            type="text"
            maxlength="500"
            placeholder="e.g. What is the difference between a process and a thread?"
            autocomplete="off"
          />
        </label>
        <label class="field search-category">
          <span>Category</span>
          <select v-model="categoryId">
            <option value="">All categories</option>
            <option v-for="category in categories" :key="category.id" :value="String(category.id)">
              {{ category.code }} - {{ category.name }}
            </option>
          </select>
        </label>
        <label class="field search-topk">
          <span>Results</span>
          <select v-model.number="topK">
            <option :value="5">5 passages</option>
            <option :value="8">8 passages</option>
            <option :value="12">12 passages</option>
          </select>
        </label>
        <button class="button button-primary search-submit" type="submit" :disabled="loading">
          {{ loading ? 'Searching...' : 'Search' }}
        </button>
      </form>

      <div class="search-hints">
        <span class="muted">Try:</span>
        <button
          v-for="example in examples"
          :key="example"
          type="button"
          class="hint-chip"
          @click="query = example"
        >
          {{ example }}
        </button>
      </div>

      <div v-if="error" class="alert alert-error" role="alert">{{ error }}</div>
    </div>

    <template v-if="searched && result">
      <div class="result-toolbar">
        <div class="result-summary">
          <span class="mode-pill">{{ modeLabel(result.mode) }}</span>
          <span class="muted">
            {{ result.faqMatches.length }} FAQ match{{ result.faqMatches.length === 1 ? '' : 'es' }} ·
            {{ result.passages.length }} passage{{ result.passages.length === 1 ? '' : 's' }}
          </span>
        </div>
        <RouterLink v-if="result.queryLogId" to="/history" class="text-link">Saved to history</RouterLink>
      </div>

      <div v-if="result.fallbackNotice" class="alert alert-warning">{{ result.fallbackNotice }}</div>
      <div v-if="result.message" class="alert alert-info">{{ result.message }}</div>

      <section v-if="result.faqMatches.length" class="result-section">
        <div class="section-heading">
          <h2>Standard FAQ answers</h2>
          <p>Curated answers are shown first because they are maintained by instructors and administrators.</p>
        </div>
        <article v-for="faq in result.faqMatches" :key="faq.faqId" class="card faq-result-card">
          <div class="card-topline">
            <span class="badge badge-accent">FAQ</span>
            <span class="muted">{{ faq.categoryName }}</span>
            <span class="badge badge-neutral">Priority {{ faq.priority }}</span>
          </div>
          <h3>{{ faq.question }}</h3>
          <p class="answer-text">{{ faq.answer }}</p>
          <div class="citation-line">Source: FAQ #{{ faq.faqId }} · Standard FAQ answer</div>
        </article>
      </section>

      <section v-if="result.answer" class="result-section">
        <div class="card ai-card">
          <div class="card-topline">
            <span class="badge badge-ai">AI-generated summary</span>
            <span class="muted">{{ result.answer.model }}</span>
          </div>
          <p class="answer-text">{{ result.answer.text }}</p>
          <p class="citation-line">
            Based only on the retrieved passages below. Cited passage numbers: {{ result.answer.citations.join(', ') }}
          </p>
        </div>
      </section>

      <section v-if="result.passages.length" class="result-section">
        <div class="section-heading">
          <h2>Document passages</h2>
          <p>Matched text with its source document and location. Keywords are highlighted.</p>
        </div>
        <article v-for="passage in result.passages" :key="passage.chunkId" class="card passage-card">
          <div class="passage-header">
            <div>
              <div class="passage-rank">Passage {{ passage.rankNo }}</div>
              <h3>{{ passage.documentTitle }}</h3>
            </div>
            <div class="passage-meta">
              <span class="badge badge-neutral">{{ passage.categoryName }}</span>
              <span class="badge badge-outline">{{ passage.fileType }}</span>
              <span class="score">score {{ Number(passage.score).toFixed(2) }}</span>
            </div>
          </div>
          <p class="passage-snippet">
            <HighlightText :segments="passage.highlightSegments" />
          </p>
          <div class="citation-line">
            Source citation: {{ passage.documentTitle }} · {{ passage.locator }}
          </div>
        </article>
      </section>

      <EmptyState
        v-if="!result.faqMatches.length && !result.passages.length"
        title="No matching course material"
        :message="result.message || 'Try different keywords or select all categories.'"
        mark="?"
      >
        <RouterLink to="/faqs" class="button button-ghost">Browse active FAQs</RouterLink>
        <button class="button button-primary" type="button" @click="clearSearch">Start a new search</button>
      </EmptyState>
    </template>

    <div v-else-if="!searched" class="card intro-card">
      <h2>How search works</h2>
      <div class="intro-grid">
        <div>
          <span class="step-number">1</span>
          <h3>Curated FAQs first</h3>
          <p>Standard answers maintained by instructors are prioritized when they match your question.</p>
        </div>
        <div>
          <span class="step-number">2</span>
          <h3>Knowledge chunks next</h3>
          <p>Your query is matched against indexed document chunks with MySQL FULLTEXT and a keyword fallback.</p>
        </div>
        <div>
          <span class="step-number">3</span>
          <h3>Cited passages</h3>
          <p>Every passage shows its document, category, chunk location, and highlighted keywords.</p>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { listCategories } from '../api/categories'
import { searchQa } from '../api/qa'
import EmptyState from '../components/EmptyState.vue'
import HighlightText from '../components/HighlightText.vue'

const route = useRoute()
const router = useRouter()

const query = ref('')
const categoryId = ref('')
const topK = ref(8)
const categories = ref([])
const loading = ref(false)
const error = ref('')
const searched = ref(false)
const result = ref(null)

const examples = [
  'difference between process and thread',
  'De Morgan law for sets',
  'hash table collision resolution',
  'strong thesis statement'
]

onMounted(async () => {
  try {
    categories.value = await listCategories()
  } catch (err) {
    error.value = err.message || 'Could not load categories.'
  }
  if (typeof route.query.q === 'string' && route.query.q.trim()) {
    query.value = route.query.q
    if (typeof route.query.category === 'string') {
      categoryId.value = route.query.category
    }
    await submit()
  }
})

function modeLabel(mode) {
  const labels = {
    FAQ: 'FAQ match',
    FULLTEXT: 'Full-text passages',
    HYBRID: 'FAQ + passages',
    LLM: 'Passages + AI summary'
  }
  return labels[mode] || mode
}

async function submit() {
  const cleaned = query.value.trim()
  if (cleaned.length < 2) {
    error.value = 'Enter at least 2 characters to search.'
    return
  }
  loading.value = true
  error.value = ''
  try {
    const payload = { query: cleaned, topK: Number(topK.value) }
    if (categoryId.value) {
      payload.categoryId = Number(categoryId.value)
    }
    result.value = await searchQa(payload)
    searched.value = true
    router.replace({
      query: {
        q: cleaned,
        ...(categoryId.value ? { category: categoryId.value } : {})
      }
    })
  } catch (err) {
    error.value = err.message || 'Search failed. Please try again.'
  } finally {
    loading.value = false
  }
}

function clearSearch() {
  query.value = ''
  categoryId.value = ''
  result.value = null
  searched.value = false
  error.value = ''
  router.replace({ query: {} })
}
</script>
