import http from './http'

export function listPublicFaqs(params = {}) {
  return http.get('/faqs', { params }).then((r) => r.data)
}

export function listManageFaqs(params = {}) {
  return http.get('/faqs/manage', { params }).then((r) => r.data)
}

export function createFaq(payload) {
  return http.post('/faqs', payload).then((r) => r.data)
}

export function updateFaq(id, payload) {
  return http.put(`/faqs/${id}`, payload).then((r) => r.data)
}

export function updateFaqStatus(id, status) {
  return http.patch(`/faqs/${id}/status`, { status }).then((r) => r.data)
}
