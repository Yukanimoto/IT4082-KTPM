import api from './api';

const reportService = {
  getDashboardSummary: () => api.get('/dashboard/summary'),
  search: (params) => api.get('/search', { params }),
  getFeeStatistics: (params) => api.get('/statistics/fees', { params }),
  options: () => api.get('/fees/options'),
  getFees: (params) => api.get('/fee-records', { params }),
  feeDetail: (id) => api.get(`/fee-records/${id}`),
  recordPayment: (body) => api.post('/payments', body),
  payments: (params) => api.get('/payments', { params }),
  paymentDetail: (id) => api.get(`/payments/${id}`),
  searchDetail: (type, id) => api.get(`/search/${type}/${id}`),
};

export default reportService;
