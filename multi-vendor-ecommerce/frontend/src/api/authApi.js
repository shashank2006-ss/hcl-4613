import { apiRequest } from './client';

export const authApi = {
  login: (credentials) =>
    apiRequest('/api/auth/login', { method: 'POST', body: credentials, auth: false }),

  register: (payload) =>
    apiRequest('/api/auth/register', { method: 'POST', body: payload, auth: false }),

  refresh: (refreshToken) =>
    apiRequest('/api/auth/refresh', { method: 'POST', body: { refreshToken }, auth: false }),

  logout: (refreshToken) =>
    apiRequest('/api/auth/logout', { method: 'POST', body: { refreshToken }, auth: false }),
};