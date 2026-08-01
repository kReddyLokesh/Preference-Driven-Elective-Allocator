import apiClient from './client'

export const electiveApi = {
  listAll: async () => {
  const response = await apiClient.get("/electives");
  console.log(response);
  return response;
},

  getById: (id) => apiClient.get(`/electives/${id}`),

  create: (payload) => apiClient.post('/electives', payload),

  update: (id, payload) => apiClient.put(`/electives/${id}`, payload),

  remove: (id) => apiClient.delete(`/electives/${id}`),

  getQuotas: (electiveId) => apiClient.get(`/electives/${electiveId}/quotas`),

  setQuotas: (electiveId, quotas) => apiClient.put(`/electives/${electiveId}/quotas`, quotas),
}
