import http from './http'

export function listUsers(params = {}) {
  return http.get('/admin/users', { params }).then((r) => r.data)
}

export function updateUserRole(id, role) {
  return http.patch(`/admin/users/${id}/role`, { role }).then((r) => r.data)
}

export function updateUserStatus(id, status) {
  return http.patch(`/admin/users/${id}/status`, { status }).then((r) => r.data)
}

export function getQueryAnalytics(params = {}) {
  return http.get('/admin/analytics/queries', { params }).then((r) => r.data)
}
