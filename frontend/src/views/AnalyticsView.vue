<template>
  <section class="page-section">
    <div class="card filter-card">
      <form class="filter-row" @submit.prevent="apply">
        <label class="field">
          <span>From</span>
          <input v-model="from" type="date" />
        </label>
        <label class="field">
          <span>To</span>
          <input v-model="to" type="date" />
        </label>
        <button class="button button-primary" type="submit" :disabled="loading">Apply</button>
        <button class="button button-ghost" type="button" :disabled="loading" @click="reset">Last 30 days</button>
      </form>
      <p class="muted small-note">Dates use UTC. With no dates selected, the last 30 days are shown.</p>
    </div>

    <div v-if="error" class="alert alert-error">{{ error }}</div>
    <div v-if="loading && !data" class="card loading-card">Loading query analytics...</div>

    <template v-if="data">
      <div class="kpi-grid">
        <div class="card kpi-card">
          <span class="kpi-label">Total queries</span>
          <strong class="kpi-value">{{ data.totalQueries }}</strong>
          <span class="kpi-note">{{ data.from }} to {{ data.to }}</span>
        </div>
        <div class="card kpi-card">
          <span class="kpi-label">Unique queries</span>
          <strong class="kpi-value">{{ data.uniqueQueries }}</strong>
          <span class="kpi-note">Normalized query text</span>
        </div>
        <div class="card kpi-card">
          <span class="kpi-label">Zero-result rate</span>
          <strong class="kpi-value">{{ data.zeroResultRate }}%</strong>
          <span class="kpi-note">{{ data.zeroResultCount }} queries with no matches</span>
        </div>
        <div class="card kpi-card">
          <span class="kpi-label">Average latency</span>
          <strong class="kpi-value">{{ data.avgLatencyMs }} ms</strong>
          <span class="kpi-note">Server-side retrieval and logging</span>
        </div>
      </div>

      <div class="analytics-grid">
        <div class="card">
          <div class="card-heading">
            <h2>Top queries</h2>
            <p>Most frequent normalized questions in the selected range.</p>
          </div>
          <div v-if="data.topQueries.length" class="table-scroll">
            <table class="data-table compact">
              <thead>
                <tr><th>Query</th><th>Count</th><th>Zero results</th></tr>
              </thead>
              <tbody>
                <tr v-for="(item, index) in data.topQueries" :key="item.query">
                  <td><span class="rank-dot">{{ index + 1 }}</span> {{ item.query }}</td>
                  <td>{{ item.count }}</td>
                  <td>{{ item.zeroResults }}</td>
                </tr>
              </tbody>
            </table>
          </div>
          <p v-else class="muted empty-inline">No queries in this range.</p>
        </div>

        <div class="card">
          <div class="card-heading">
            <h2>Top cited documents</h2>
            <p>Documents returned most often as passage sources.</p>
          </div>
          <div v-if="data.topDocuments.length" class="table-scroll">
            <table class="data-table compact">
              <thead>
                <tr><th>Document</th><th>Citations</th></tr>
              </thead>
              <tbody>
                <tr v-for="item in data.topDocuments" :key="`${item.documentId}-${item.title}`">
                  <td>
                    {{ item.title }}
                    <span v-if="!item.documentId" class="badge badge-neutral">deleted</span>
                  </td>
                  <td>{{ item.citationCount }}</td>
                </tr>
              </tbody>
            </table>
          </div>
          <p v-else class="muted empty-inline">No passage citations in this range.</p>
        </div>
      </div>

      <div class="card">
        <div class="card-heading">
          <h2>Recent queries</h2>
          <p>The latest 20 questions from all users in the selected range.</p>
        </div>
        <div v-if="data.recentQueries.length" class="table-scroll">
          <table class="data-table compact">
            <thead>
              <tr><th>Time</th><th>User</th><th>Query</th><th>Mode</th><th>Results</th></tr>
            </thead>
            <tbody>
              <tr v-for="item in data.recentQueries" :key="item.id">
                <td>{{ formatDate(item.createdAt) }}</td>
                <td>
                  <strong>{{ item.username }}</strong>
                  <p class="cell-subtle">{{ item.fullName }}</p>
                </td>
                <td>{{ item.queryText }}</td>
                <td><span class="badge badge-neutral">{{ item.mode }}</span></td>
                <td>
                  <span :class="item.resultCount === 0 ? 'text-danger' : ''">{{ item.resultCount }}</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <p v-else class="muted empty-inline">No recent queries in this range.</p>
      </div>
    </template>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getQueryAnalytics } from '../api/admin'

const from = ref('')
const to = ref('')
const data = ref(null)
const loading = ref(false)
const error = ref('')

onMounted(() => load())

async function load() {
  loading.value = true
  error.value = ''
  try {
    const params = {}
    if (from.value) params.from = from.value
    if (to.value) params.to = to.value
    data.value = await getQueryAnalytics(params)
  } catch (err) {
    error.value = err.message || 'Could not load analytics.'
  } finally {
    loading.value = false
  }
}

function apply() {
  if (from.value && to.value && from.value > to.value) {
    error.value = 'The From date must not be after the To date.'
    return
  }
  load()
}

function reset() {
  from.value = ''
  to.value = ''
  load()
}

function formatDate(value) {
  if (!value) return '-'
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? value
    : date.toLocaleString(undefined, { month: 'short', day: '2-digit', hour: '2-digit', minute: '2-digit' })
}
</script>
