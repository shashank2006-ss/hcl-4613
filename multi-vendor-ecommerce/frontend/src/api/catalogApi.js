import { apiRequest } from './client';

export const catalogApi = {
  getCategories: () => apiRequest('/api/categories', { auth: false }),

  searchProducts: ({ q, categoryId, minPrice, maxPrice, page = 0, size = 12, sort } = {}) => {
    const params = new URLSearchParams();
    if (q) params.set('q', q);
    if (categoryId) params.set('categoryId', categoryId);
    if (minPrice) params.set('minPrice', minPrice);
    if (maxPrice) params.set('maxPrice', maxPrice);
    if (sort) params.set('sort', sort);
    params.set('page', page);
    params.set('size', size);
    return apiRequest(`/api/products?${params.toString()}`, { auth: false });
  },

  getProduct: (id) => apiRequest(`/api/products/${id}`, { auth: false }),

  getInventory: (productId) =>
    apiRequest(`/api/inventory/products/${productId}`, { auth: false }),

  getProductReviews: (productId, page = 0, size = 10) =>
    apiRequest(`/api/products/${productId}/reviews?page=${page}&size=${size}`, { auth: false }),

  getReviewSummary: (productId) =>
    apiRequest(`/api/reviews/products/${productId}/summary`),
};