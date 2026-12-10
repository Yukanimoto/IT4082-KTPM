import axios from 'axios';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api',
  headers: {
    'Content-Type': 'application/json',
  },
});

// Tu dong gan JWT token vao moi request
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) {
    config.headers = config.headers || {};
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Tu dong xu ly khi token het han
api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status;
    const url = error.config?.url || '';

    if (status === 401 && !url.includes('/auth/login')) {
      localStorage.removeItem('token');
      localStorage.removeItem('user');
      // Let the current request reject first so the page can display a useful
      // message, then notify the app that the session must be renewed.
      window.dispatchEvent(new CustomEvent('auth:expired'));
    }

    if (status === 401 && !error.response?.data?.message) {
      error.response.data = {
        message: 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.',
      };
    }

    if (status === 403 && !error.response?.data?.message) {
      error.response.data = {
        message: 'Tài khoản không có quyền thực hiện thao tác này.',
      };
    }
    return Promise.reject(error);
  }
);

export default api;