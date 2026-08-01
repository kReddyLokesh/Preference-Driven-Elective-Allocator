import apiClient from './client'

export const authApi = {
  login: (email, password) => apiClient.post('/auth/login', { email, password }),

  register: (payload) => apiClient.post('/auth/register', payload),
}
