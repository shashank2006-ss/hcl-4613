import { apiRequest } from './client';

export const cartApi = {
  getCart: () => apiRequest('/api/cart'),

  addItem: (productId, quantity = 1) =>
    apiRequest('/api/cart/items', { method: 'POST', body: { productId, quantity } }),

  updateQuantity: (itemId, quantity) =>
    apiRequest(`/api/cart/items/${itemId}`, { method: 'PUT', body: { quantity } }),

  removeItem: (itemId) =>
    apiRequest(`/api/cart/items/${itemId}`, { method: 'DELETE' }),

  getWishlist: () => apiRequest('/api/cart/wishlist'),

  addToWishlist: (productId) =>
    apiRequest(`/api/cart/wishlist/${productId}`, { method: 'POST' }),

  removeFromWishlist: (productId) =>
    apiRequest(`/api/cart/wishlist/${productId}`, { method: 'DELETE' }),
};