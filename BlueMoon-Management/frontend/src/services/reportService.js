import api from './api';

const reportService = {
  getDashboardSummary: () => api.get('/dashboard/summary'),
  search: (params) => api.get('/search', { params }),
  getFeeStatistics: (params) => api.get('/statistics/fees', { params }),
};

export default reportService;