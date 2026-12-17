import http from './http'

export function listDocuments(params = {}) {
  return http.get('/documents', { params }).then((r) => r.data)
}

export function getDocument(id) {
  return http.get(`/documents/${id}`).then((r) => r.data)
}

export function uploadDocument(formData) {
  return http
    .post('/documents', formData, { headers: { 'Content-Type': 'multipart/form-data' } })
    .then((r) => r.data)
}

export function deleteDocument(id) {
  return http.delete(`/documents/${id}`).then((r) => r.data)
}

export function downloadDocument(id, filename) {
  return http.get(`/documents/${id}/file`, { responseType: 'blob' }).then((response) => {
    const url = window.URL.createObjectURL(new Blob([response.data]))
    const link = document.createElement('a')
    link.href = url
    link.download = filename || 'document'
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
  })
}
