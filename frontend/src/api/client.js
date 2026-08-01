import axios from 'axios'

// In dev, Vite's proxy (vite.config.js) forwards /api/* to localhost:8080, so
// a relative baseURL works without CORS friction. In production, set
// VITE_API_BASE_URL to the deployed backend's URL at build time.
const baseURL = import.meta.env.VITE_API_BASE_URL || '/api'

const apiClient = axios.create({ baseURL })

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// A 401 here means the token is missing/expired/invalid -- the backend's
// JwtAuthFilter and GlobalExceptionHandler both return 401 in that case
// (see backend/security/JwtAuthFilter.java and exception/GlobalExceptionHandler.java).
// Clearing storage and bouncing to /login keeps the app from getting stuck
// showing a broken authenticated view.
apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
    }
    return Promise.reject(error)
  }
)

export default apiClient
