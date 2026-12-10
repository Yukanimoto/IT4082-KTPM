import api from './api';

const reportService = {
  getDashboardSummary: () => api.get('/dashboard/summary'),
  search: (params) => api.get('/search', { params }),
  getFeeStatistics: (params) => api.get('/statistics/fees', { params }),
  feeExportOptions: () => Promise.all([api.get('/fees/types'), api.get('/fees/campaigns')]),
  exportFeeStatistics: (data) => api.post('/statistics/fees/export', data, { responseType: 'blob' }),
};

export default reportService;