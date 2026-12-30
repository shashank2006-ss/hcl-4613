import { API_BASE_URL, apiRequest, getStoredAuth } from './client';

export const vendorApi = {
  // Onboarding & Profile
  getMyVendorProfile: () => apiRequest('/api/vendors/me'),
  applyVendor: (payload) =>
    apiRequest('/api/vendors/applications', { method: 'POST', body: payload }),
  uploadDocument: (payload) =>
    apiRequest('/api/vendors/me/documents', { method: 'POST', body: payload }),
  uploadDocumentFile: (documentType, file) => {
    const formData = new FormData();
    formData.append('documentType', documentType);
    formData.append('file', file);
    return apiRequest('/api/vendors/me/documents/upload', { method: 'POST', body: formData });
  },
  openProtectedDocument: async (fileUrl) => {
    if (!fileUrl) return;
    if (fileUrl.startsWith('http://') || fileUrl.startsWith('https://')) {
      window.open(fileUrl, '_blank', 'noopener,noreferrer');
      return;
    }
    const stored = getStoredAuth();
    const res = await fetch(`${API_BASE_URL}${fileUrl}`, {
      headers: stored?.accessToken ? { Authorization: `Bearer ${stored.accessToken}` } : {},
    });
    if (!res.ok) throw new Error('Unable to load KYC document');
    const blob = await res.blob();
    const objectUrl = URL.createObjectURL(blob);
    window.open(objectUrl, '_blank', 'noopener,noreferrer');
  },

  // Vendor Products
  getMyProducts: (page = 0, size = 20) =>
    apiRequest(`/api/products/me?page=${page}&size=${size}`),
  createProduct: (payload) =>
    apiRequest('/api/products', { method: 'POST', body: payload }),
  updateProduct: (id, payload) =>
    apiRequest(`/api/products/${id}`, { method: 'PUT', body: payload }),
  deactivateProduct: (id) =>
    apiRequest(`/api/products/${id}`, { method: 'DELETE' }),

  // Vendor Inventory
  updateStock: (productId, quantityAvailable) =>
    apiRequest(`/api/inventory/products/${productId}`, {
      method: 'PUT',
      body: { quantityAvailable: Number(quantityAvailable) },
    }),
  getLowStock: (threshold = 5) =>
    apiRequest(`/api/inventory/me/low-stock?threshold=${threshold}`),
  uploadProductImage: (file) => {
    const formData = new FormData();
    formData.append('file', file);
    return apiRequest('/api/products/images', { method: 'POST', body: formData });
  },

  // Vendor Suborders & Earnings
  getMyOrders: (page = 0, size = 20) =>
    apiRequest(`/api/vendors/me/orders?page=${page}&size=${size}`),
  updateSuborderStatus: (vendorOrderId, status) =>
    apiRequest(`/api/vendors/me/orders/${vendorOrderId}/status`, {
      method: 'PATCH',
      body: { status },
    }),
  getEarnings: () => apiRequest('/api/vendors/me/earnings'),
};