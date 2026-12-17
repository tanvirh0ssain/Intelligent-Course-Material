import http from './http'

export function listCategories(params = {}) {
  return http.get('/categories', { params }).then((r) => r.data)
}

export function createCategory(payload) {
  return http.post('/categories', payload).then((r) => r.data)
}

export function updateCategory(id, payload) {
  return http.put(`/categories/${id}`, payload).then((r) => r.data)
}

export function updateCategoryStatus(id, active) {
  return http.patch(`/categories/${id}/status`, { active }).then((r) => r.data)
}

export function deleteCategory(id) {
  return http.delete(`/categories/${id}`).then((r) => r.data)
}
