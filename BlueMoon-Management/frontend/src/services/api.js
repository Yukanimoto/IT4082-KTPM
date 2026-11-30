import axios from 'axios';
const api=axios.create({baseURL:import.meta.env.VITE_API_URL || 'http://localhost:8080/api'});
api.interceptors.request.use(config=>{
 const token=sessionStorage.getItem('token');
 if(token) config.headers.Authorization=`Bearer ${token}`;
 return config;
});
api.interceptors.response.use(r=>r,e=>{
 if(e.response?.status===401 && sessionStorage.getItem('token') && !e.config?.url?.endsWith('/login')) {
  sessionStorage.removeItem('token'); window.dispatchEvent(new Event('auth-expired'));
 }
 return Promise.reject(e);
});
export function errorText(e){return e.response?.data?.message || (e.response?.status===403?'Bạn không có quyền thực hiện chức năng này.':'Không thể thực hiện yêu cầu. Kiểm tra kết nối và dữ liệu.');}
export default api;
