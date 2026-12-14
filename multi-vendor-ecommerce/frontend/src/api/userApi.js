import { apiRequest } from './client';

export const userApi = {
  getProfile: () => apiRequest('/api/users/me'),
  saveProfile: (profile) => apiRequest('/api/users/me', { method: 'PUT', body: profile }),
  getAddresses: () => apiRequest('/api/users/me/addresses'),
  addAddress: (address) => apiRequest('/api/users/me/addresses', { method: 'POST', body: address }),
  deleteAddress: (id) => apiRequest(`/api/users/me/addresses/${id}`, { method: 'DELETE' }),
};