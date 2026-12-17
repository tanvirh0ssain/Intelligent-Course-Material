import axios from 'axios'

const http = axios.create({
  baseURL: '/api',
  timeout: 25000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('cq_token')
  if (token) {
    config.headers = config.headers || {}
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error) => {
    const response = error.response
    const data = response?.data || {}
    const apiError = {
      status: response?.status || 0,
      code: data.code || 'NETWORK_ERROR',
      message:
        data.message ||
        (response ? 'The request could not be completed.' : 'Cannot reach the server. Is the backend running?'),
      fieldErrors: data.fieldErrors || [],
      details: data.details || {}
    }

    if (response?.status === 401 && !String(error.config?.url || '').includes('/auth/login')) {
      localStorage.removeItem('cq_token')
      localStorage.removeItem('cq_user')
      if (!window.location.pathname.startsWith('/login')) {
        window.location.assign('/login')
      }
    }
    return Promise.reject(apiError)
  }
)

export default http
