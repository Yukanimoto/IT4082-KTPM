import api from './api';

const feeService = {
  types: () => api.get('/fees/types'),
  createType: (data) => api.post('/fees/types', data),
  updateType: (id, data) => api.put(`/fees/types/${id}`, data),
  deleteType: (id) => api.delete(`/fees/types/${id}`),
  campaigns: () => api.get('/fees/campaigns'),
  activeHouseholds: campaignId => api.get('/fees/active-households', { params: { campaignId } }),
  contributionMembers: householdId => api.get(`/fees/households/${householdId}/members`),
  createReceivable: (data) => api.post('/fees/receivables', data),
  voluntaryContributions: () => api.get('/fees/voluntary-contributions'),
  voluntaryContributionTotals: () => api.get('/fees/voluntary-contributions/totals'),
  addVoluntaryContribution: (data) => api.post('/fees/voluntary-contributions', data),
  createCampaign: (data) => api.post('/fees/campaigns', data),
  updateCampaign: (id, data) => api.put(`/fees/campaigns/${id}`, data),
  closeCampaign: (id) => api.post(`/fees/campaigns/${id}/close`),
  receivables: (params) => api.get('/fees/receivables', { params }),
  pay: (id, data) => api.post(`/fees/records/${id}/payments`, data),
  paymentMembers: (id) => api.get(`/fees/records/${id}/members`),
  paymentHistory: (params) => api.get('/fees/payments', { params }),
  exportPayments: (params) => api.get('/fees/payments/export', { params, responseType: 'blob' }),
  recordPayments: (id, params) => api.get(`/fees/records/${id}/payments`, { params }),
};

export default feeService;