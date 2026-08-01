import apiClient from './client'

export const allocationApi = {
  simulate: (payload) => apiClient.post('/allocation/simulate', payload || {}),

  finalize: (payload) => apiClient.post('/allocation/finalize', payload || {}),

  myStatus: () => apiClient.get('/allocation/me'),
}

export const reallocationApi = {
  dropMySeat: (electiveId) => apiClient.post('/reallocation/drop', null, { params: { electiveId } }),

  getPendingOffers: () => apiClient.get('/reallocation/offers/pending'),

  acceptOffer: (offerId) => apiClient.post(`/reallocation/offers/${offerId}/accept`),

  declineOffer: (offerId) => apiClient.post(`/reallocation/offers/${offerId}/decline`),
}

export const dashboardApi = {
  admin: () => apiClient.get('/dashboard/admin'),

  facultyRoster: (electiveId) => apiClient.get(`/dashboard/faculty/${electiveId}/roster`),
}

export const auditLogApi = {
  byTarget: (entityType, entityId) =>
    apiClient.get('/audit-logs/by-target', { params: { entityType, entityId } }),

  byActor: (actorId) => apiClient.get(`/audit-logs/by-actor/${actorId}`),
}
