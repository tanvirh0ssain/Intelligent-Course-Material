<template>
  <section class="page-section">
    <div class="page-actions">
      <div>
        <p class="muted">
          {{ isSiteWideRepository
            ? 'Review and manage every document in the site-wide repository.'
            : 'Upload and manage your own course materials. Search still covers every READY document.' }}
        </p>
      </div>
      <button class="button button-primary" type="button" @click="openUpload">Upload Document</button>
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
            <option value="">Any status</option>
            <option value="READY">Ready</option>
            <option value="PROCESSING">Processing</option>
            <option value="FAILED">Failed</option>
          </select>
        </label>
        <label class="field">
          <span>Type</span>
          <select v-model="filters.fileType">
            <option value="">Any type</option>
            <option value="PDF">PDF</option>
            <option value="DOCX">DOCX</option>
            <option value="TXT">TXT</option>
            <option value="MD">MD</option>
          </select>
        </label>
        <label class="field">
          <span>Tag</span>
          <input v-model.trim="filters.tag" type="text" placeholder="e.g. threads" />
        </label>
        <label class="field grow">
          <span>Title search</span>
          <input v-model.trim="filters.keyword" type="text" placeholder="Search by title" />
        </label>
        <button class="button button-primary" type="submit">Filter</button>
        <button class="button button-ghost" type="button" @click="clearFilters">Clear</button>
      </form>
    </div>

    <div v-if="error" class="alert alert-error">{{ error }}</div>

    <div class="card table-card">
      <div v-if="loading && !documents.length" class="loading-card">Loading documents...</div>
      <div v-else-if="documents.length" class="table-scroll">
        <table class="data-table">
          <thead>
            <tr>
              <th>Title</th>
              <th>Category</th>
              <th>Type</th>
              <th>Size</th>
              <th>Chunks</th>
              <th>Downloads</th>
              <th>Status</th>
              <th v-if="isSiteWideRepository">Owner</th>
              <th>Uploaded</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="doc in documents" :key="doc.id">
              <td>
                <strong>{{ doc.title }}</strong>
                <p v-if="doc.description" class="cell-subtle">{{ doc.description }}</p>
                <div v-if="doc.tags" class="tag-list">
                  <span v-for="tag in doc.tags.split(',')" :key="tag" class="tag-pill">{{ tag }}</span>
                </div>
                <p v-if="doc.status === 'FAILED' && doc.errorMessage" class="cell-error">{{ doc.errorMessage }}</p>
              </td>
              <td>{{ doc.categoryName }}</td>
              <td><span class="badge badge-outline">{{ doc.fileType }}</span></td>
              <td>{{ formatBytes(doc.fileSize) }}</td>
              <td>{{ doc.chunkCount }}</td>
              <td>{{ doc.downloadCount }}</td>
              <td><StatusBadge :status="doc.status" /></td>
              <td v-if="isSiteWideRepository">{{ doc.uploadedByName }}</td>
              <td>{{ formatDate(doc.createdAt) }}</td>
              <td>
                <div class="row-actions">
                  <button class="button button-small button-ghost" type="button" @click="download(doc.id, doc.originalFilename)">
                    Download
                  </button>
                  <button class="button button-small button-danger-ghost" type="button" @click="remove(doc)">
                    Delete
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <EmptyState
        v-else
        title="No documents found"
        message="Upload a PDF, DOCX, TXT, or MD course document to make it searchable."
        mark="+"
      >
        <button class="button button-primary" type="button" @click="openUpload">Upload Document</button>
      </EmptyState>
      <PaginationBar
        v-if="documents.length"
        :page="page"
        :total-pages="totalPages"
        :total-elements="totalElements"
        @change="load"
      />
    </div>

    <BaseModal :open="showUpload" title="Upload Document" wide @close="closeUpload">
      <form class="form-stack" @submit.prevent="submitUpload">
        <label class="field">
          <span>Title *</span>
          <input v-model.trim="uploadForm.title" type="text" maxlength="200" placeholder="e.g. Operating Systems - Week 3 Notes" />
        </label>
        <label class="field">
          <span>Category *</span>
          <select v-model="uploadForm.categoryId">
            <option value="">Select an active category</option>
            <option v-for="category in categories" :key="category.id" :value="String(category.id)">
              {{ category.code }} - {{ category.name }}
            </option>
          </select>
        </label>
        <label class="field">
          <span>Description</span>
          <textarea v-model.trim="uploadForm.description" rows="2" maxlength="1000" placeholder="Optional short description"></textarea>
        </label>
        <label class="field">
          <span>Tags</span>
          <input v-model.trim="uploadForm.tags" type="text" maxlength="255" placeholder="e.g. threads, review, week 3" />
          <small class="field-hint">Comma-separated. Stored in lowercase and searchable from the document filters.</small>
        </label>
        <label class="field">
          <span>File * (PDF, DOCX, TXT, MD; max 20 MB)</span>
          <input ref="fileInput" type="file" accept=".pdf,.docx,.txt,.md" @change="onFileChange" />
        </label>
        <p v-if="uploadForm.file" class="muted">Selected: {{ uploadForm.file.name }} ({{ formatBytes(uploadForm.file.size) }})</p>

        <div v-if="duplicateInfo" class="alert alert-warning">
          {{ uploadFormError }}
          <div>Existing document: <strong>{{ duplicateInfo.existingTitle }}</strong> (ID {{ duplicateInfo.existingDocumentId }})</div>
        </div>
        <div v-else-if="uploadFormError" class="alert alert-error">{{ uploadFormError }}</div>

        <div class="modal-actions">
          <button class="button button-ghost" type="button" :disabled="uploading" @click="closeUpload">Cancel</button>
          <button class="button button-primary" type="submit" :disabled="uploading">
            {{ uploading ? 'Uploading and indexing...' : 'Upload' }}
          </button>
        </div>
      </form>
    </BaseModal>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { listCategories } from '../api/categories'
import { deleteDocument, downloadDocument, listDocuments, uploadDocument } from '../api/documents'
import { useToastStore } from '../stores/toast'
import BaseModal from '../components/BaseModal.vue'
import EmptyState from '../components/EmptyState.vue'
import PaginationBar from '../components/PaginationBar.vue'
import StatusBadge from '../components/StatusBadge.vue'

const route = useRoute()
const toast = useToastStore()
const isSiteWideRepository = computed(() => Boolean(route.meta.adminRepository))
const isOwnDocuments = computed(() => Boolean(route.meta.ownDocuments))

const categories = ref([])
const documents = ref([])
const page = ref(0)
const totalPages = ref(0)
const totalElements = ref(0)
const size = 10
const loading = ref(false)
const error = ref('')

const filters = reactive({
  categoryId: '',
  status: '',
  fileType: '',
  tag: '',
  keyword: ''
})

const showUpload = ref(false)
const uploading = ref(false)
const uploadFormError = ref('')
const duplicateInfo = ref(null)
const fileInput = ref(null)
const uploadForm = reactive({
  title: '',
  categoryId: '',
  description: '',
  tags: '',
  file: null
})

onMounted(async () => {
  try {
    categories.value = await listCategories()
  } catch {
    // List can still load without category filter options.
  }
  await load(0)
})

watch(
  () => [route.meta.adminRepository, route.meta.ownDocuments],
  () => load(0)
)

async function load(targetPage = page.value) {
  loading.value = true
  error.value = ''
  try {
    const params = { page: targetPage, size }
    if (isOwnDocuments.value) params.mine = true
    if (filters.categoryId) params.categoryId = Number(filters.categoryId)
    if (filters.status) params.status = filters.status
    if (filters.fileType) params.fileType = filters.fileType
    if (filters.tag) params.tag = filters.tag
    if (filters.keyword) params.keyword = filters.keyword
    const data = await listDocuments(params)
    documents.value = data.content
    page.value = data.page
    totalPages.value = data.totalPages
    totalElements.value = data.totalElements
  } catch (err) {
    error.value = err.message || 'Could not load documents.'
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
  filters.fileType = ''
  filters.tag = ''
  filters.keyword = ''
  load(0)
}

function resetUploadForm() {
  uploadForm.title = ''
  uploadForm.categoryId = ''
  uploadForm.description = ''
  uploadForm.tags = ''
  uploadForm.file = null
  uploadFormError.value = ''
  duplicateInfo.value = null
  if (fileInput.value) fileInput.value.value = ''
}

function openUpload() {
  resetUploadForm()
  showUpload.value = true
}

function closeUpload() {
  if (uploading.value) return
  showUpload.value = false
}

function onFileChange(event) {
  uploadForm.file = event.target.files?.[0] || null
}

async function submitUpload() {
  uploadFormError.value = ''
  duplicateInfo.value = null
  if (!uploadForm.title) {
    uploadFormError.value = 'Title is required.'
    return
  }
  if (!uploadForm.categoryId) {
    uploadFormError.value = 'Select a category.'
    return
  }
  if (!uploadForm.file) {
    uploadFormError.value = 'Choose a file to upload.'
    return
  }
  uploading.value = true
  try {
    const formData = new FormData()
    formData.append('title', uploadForm.title)
    formData.append('categoryId', uploadForm.categoryId)
    if (uploadForm.description) formData.append('description', uploadForm.description)
    if (uploadForm.tags) formData.append('tags', uploadForm.tags)
    formData.append('file', uploadForm.file)
    const created = await uploadDocument(formData)
    if (created.status === 'FAILED') {
      toast.error(`Document saved but extraction failed: ${created.errorMessage}`)
    } else {
      toast.success(`Uploaded "${created.title}" — ${created.chunkCount} chunk${created.chunkCount === 1 ? '' : 's'} indexed.`)
    }
    showUpload.value = false
    await load(0)
  } catch (err) {
    uploadFormError.value = err.message || 'Upload failed.'
    if (err.code === 'DUPLICATE_DOCUMENT') {
      duplicateInfo.value = err.details || {}
    }
  } finally {
    uploading.value = false
  }
}

async function remove(doc) {
  const confirmed = window.confirm(
    `Delete "${doc.title}"? Its extracted chunks will be removed from search. Historical citations keep a snapshot.`
  )
  if (!confirmed) return
  try {
    await deleteDocument(doc.id)
    toast.success('Document deleted.')
    await load(page.value)
  } catch (err) {
    toast.error(err.message || 'Could not delete document.')
  }
}

async function download(id, filename) {
  try {
    await downloadDocument(id, filename)
  } catch (err) {
    toast.error(err.message || 'Could not download the file.')
  }
}

function formatBytes(bytes) {
  if (!bytes && bytes !== 0) return '-'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

function formatDate(value) {
  if (!value) return '-'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString()
}
</script>
