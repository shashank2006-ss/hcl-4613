import { apiRequest } from './client';

export const adminApi = {
  // Vendors
  listVendors: (page = 0, size = 20) =>
    apiRequest(`/api/admin/vendors?page=${page}&size=${size}`),
  decideVendor: (vendorId, decision, remarks = '') =>
    apiRequest(`/api/admin/vendors/${vendorId}/decision`, {
      method: 'PATCH',
      body: { decision, remarks },
    }),
  reviewVendorDocument: (vendorId, documentId, status, remarks = '') =>
    apiRequest(`/api/admin/vendors/${vendorId}/documents/${documentId}/review`, {
      method: 'PATCH',
      body: { status, remarks },
    }),
  updateCommission: (vendorId, commissionRate) =>
    apiRequest(`/api/admin/vendors/${vendorId}/commission`, {
      method: 'PATCH',
      body: { commissionRate: Number(commissionRate) },
    }),

  // Categories & Products
  listProducts: (page = 0, size = 50) =>
    apiRequest(`/api/admin/products?page=${page}&size=${size}`),
  createCategory: (payload) =>
    apiRequest('/api/categories', { method: 'POST', body: payload }),
  deleteCategory: (id) =>
    apiRequest(`/api/categories/${id}`, { method: 'DELETE' }),
  moderateProduct: (productId, status) =>
    apiRequest(`/api/admin/products/${productId}/status`, {
      method: 'PATCH',
      body: { status },
    }),

  // Orders & Payments/Refunds
  listOrders: (page = 0, size = 20) =>
    apiRequest(`/api/admin/orders?page=${page}&size=${size}`),
  getPaymentByOrder: (orderId) =>
    apiRequest(`/api/payments/orders/${orderId}`),
  issueRefund: (paymentId, amount, reason) =>
    apiRequest(`/api/payments/${paymentId}/refunds`, {
      method: 'POST',
      body: { amount: amount ? Number(amount) : null, reason },
    }),

  // Users
  listUsers: (page = 0, size = 20) =>
    apiRequest(`/api/admin/users?page=${page}&size=${size}`),
  updateUserStatus: (userId, status) =>
    apiRequest(`/api/admin/users/${userId}/status`, {
      method: 'PATCH',
      body: { status },
    }),
};