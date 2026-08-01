import apiClient from './client'

export const preferenceApi = {
  getMine: () => apiClient.get('/preferences/me'),

  submit: (rankedElectives) =>
    apiClient.post('/preferences', { rankedElectives }),

  windowStatus: () => apiClient.get('/preferences/window-status'),
}
