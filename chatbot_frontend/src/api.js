// Centralized API base + axios instance that attaches the JWT automatically.
const API_BASE = process.env.REACT_APP_API_BASE || '';

import axios from 'axios';

export const apiBase = API_BASE;

const api = axios.create({ baseURL: API_BASE });

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) {
    config.headers = config.headers || {};
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

export default api;
