import http from './http'

export function searchQa(payload) {
  return http.post('/qa/search', payload).then((r) => r.data)
}

export function getHistory(params = {}) {
  return http.get('/qa/history', { params }).then((r) => r.data)
}

export function getHistoryDetail(id) {
  return http.get(`/qa/history/${id}`).then((r) => r.data)
}
