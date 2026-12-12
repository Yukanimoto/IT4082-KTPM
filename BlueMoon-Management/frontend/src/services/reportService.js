import api from './api';

const reportService = {
  getDashboardSummary: (_params, config = {}) => api.get('/dashboard/summary', config),
  search: (params, config = {}) => api.get('/search', { ...config, params }),
  getFeeStatistics: (params, config = {}) => api.get('/statistics/fees', { ...config, params }),
  options: () => api.get('/fees/options'),
  getFees: (params, config = {}) => api.get('/fee-records', { ...config, params }),
  feeDetail: (id, params) => api.get(`/fee-records/${id}`, { params }),
  recordPayment: (body) => api.post('/payments', body),
  payments: (params, config = {}) => api.get('/payments', { ...config, params }),
  paymentDetail: (id) => api.get(`/payments/${id}`),
  searchDetail: (type, id) => api.get(`/search/${type}/${id}`),
};

export default reportService;
