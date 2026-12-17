<template>
  <section class="page-section">
    <div class="page-actions">
      <p class="muted">Create course categories, deactivate retired ones, and keep uploads organized.</p>
      <button class="button button-primary" type="button" @click="openCreate">New Category</button>
    </div>

    <div v-if="error" class="alert alert-error">{{ error }}</div>

    <div class="card table-card">
      <div v-if="loading && !categories.length" class="loading-card">Loading categories...</div>
      <div v-else-if="categories.length" class="table-scroll">
        <table class="data-table">
          <thead>
            <tr>
              <th>Code</th>
              <th>Name</th>
              <th>Documents</th>
              <th>FAQs</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="category in categories" :key="category.id">
              <td><strong>{{ category.code }}</strong></td>
              <td>
                {{ category.name }}
                <p v-if="category.description" class="cell-subtle">{{ category.description }}</p>
              </td>
              <td>{{ category.documentCount }}</td>
              <td>{{ category.faqCount }}</td>
              <td><StatusBadge :status="category.active ? 'ACTIVE' : 'INACTIVE'" /></td>
              <td>
                <div class="row-actions">
                  <button class="button button-small button-ghost" type="button" @click="openEdit(category)">Edit</button>
                  <button
                    class="button button-small button-ghost"
                    type="button"
                    :disabled="busyId === category.id"
                    @click="toggle(category)"
                  >
                    {{ category.active ? 'Deactivate' : 'Activate' }}
                  </button>
                  <button
                    class="button button-small button-danger-ghost"
                    type="button"
                    :disabled="busyId === category.id || category.documentCount > 0 || category.faqCount > 0"
                    :title="category.documentCount > 0 || category.faqCount > 0 ? 'Referenced categories must be deactivated, not deleted.' : 'Delete category'"
                    @click="remove(category)"
                  >
                    Delete
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <EmptyState v-else title="No categories yet" message="Create a category before instructors upload documents." mark="+">
        <button class="button button-primary" type="button" @click="openCreate">New Category</button>
      </EmptyState>
    </div>

    <BaseModal :open="showEditor" :title="editingId ? 'Edit Category' : 'New Category'" @close="closeEditor">
      <form class="form-stack" @submit.prevent="save">
        <label class="field">
          <span>Name *</span>
          <input v-model.trim="form.name" type="text" maxlength="100" placeholder="e.g. Computer Science Fundamentals" />
        </label>
        <label class="field">
          <span>Code *</span>
          <input v-model.trim="form.code" type="text" maxlength="30" placeholder="e.g. CS101" />
          <small class="field-hint">2-30 letters, digits, underscore, or hyphen. Stored in uppercase.</small>
        </label>
        <label class="field">
          <span>Description</span>
          <textarea v-model.trim="form.description" rows="3" maxlength="500" placeholder="Optional description"></textarea>
        </label>
        <div v-if="formError" class="alert alert-error">{{ formError }}</div>
        <div class="modal-actions">
          <button class="button button-ghost" type="button" :disabled="saving" @click="closeEditor">Cancel</button>
          <button class="button button-primary" type="submit" :disabled="saving">
            {{ saving ? 'Saving...' : 'Save Category' }}
          </button>
        </div>
      </form>
    </BaseModal>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import {
  createCategory,
  deleteCategory,
  listCategories,
  updateCategory,
  updateCategoryStatus
} from '../api/categories'
import { useToastStore } from '../stores/toast'
import BaseModal from '../components/BaseModal.vue'
import EmptyState from '../components/EmptyState.vue'
import StatusBadge from '../components/StatusBadge.vue'

const toast = useToastStore()
const categories = ref([])
const loading = ref(false)
const error = ref('')
const busyId = ref(null)

const showEditor = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formError = ref('')
const form = reactive({ name: '', code: '', description: '' })

onMounted(() => load())

async function load() {
  loading.value = true
  error.value = ''
  try {
    categories.value = await listCategories({ includeInactive: true })
  } catch (err) {
    error.value = err.message || 'Could not load categories.'
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.name = ''
  form.code = ''
  form.description = ''
  formError.value = ''
}

function openCreate() {
  editingId.value = null
  resetForm()
  showEditor.value = true
}

function openEdit(category) {
  editingId.value = category.id
  form.name = category.name
  form.code = category.code
  form.description = category.description || ''
  formError.value = ''
  showEditor.value = true
}

function closeEditor() {
  if (saving.value) return
  showEditor.value = false
}

async function save() {
  formError.value = ''
  if (!form.name || !form.code) {
    formError.value = 'Name and code are required.'
    return
  }
  saving.value = true
  try {
    const payload = { name: form.name, code: form.code, description: form.description || null }
    if (editingId.value) {
      await updateCategory(editingId.value, payload)
      toast.success('Category updated.')
    } else {
      await createCategory(payload)
      toast.success('Category created.')
    }
    showEditor.value = false
    await load()
  } catch (err) {
    formError.value = err.message || 'Could not save category.'
  } finally {
    saving.value = false
  }
}

async function toggle(category) {
  const next = !category.active
  if (!window.confirm(`${next ? 'Activate' : 'Deactivate'} ${category.code}?`)) return
  busyId.value = category.id
  try {
    await updateCategoryStatus(category.id, next)
    toast.success(next ? 'Category activated.' : 'Category deactivated.')
    await load()
  } catch (err) {
    toast.error(err.message || 'Could not update category.')
  } finally {
    busyId.value = null
  }
}

async function remove(category) {
  if (!window.confirm(`Delete category ${category.code}? This cannot be undone.`)) return
  busyId.value = category.id
  try {
    await deleteCategory(category.id)
    toast.success('Category deleted.')
    await load()
  } catch (err) {
    toast.error(err.message || 'Could not delete category.')
  } finally {
    busyId.value = null
  }
}
</script>
