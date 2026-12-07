import axios from 'axios';
const baseURL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api/v1';
export const api = axios.create({ baseURL, timeout: 5000, headers: { 'Content-Type': 'application/json' } });
api.interceptors.request.use((config) => {
 const token = localStorage.getItem('workboard.token');
 if (token) config.headers.Authorization = `Bearer ${token}`;
 return config;
});
export const authApi = {
 login: (email, password) => api.post('/auth/login', { email, password }).then((r) => r.data),
 register: (name, email, password) => api.post('/auth/register', { name, email, password }).then((r) => r.data),
 me: () => api.get('/me').then((r) => r.data),
};
