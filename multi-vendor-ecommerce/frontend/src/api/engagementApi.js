import { apiRequest } from './client';

export const engagementApi = {
  submitReview: (payload) =>
    apiRequest('/api/reviews', { method: 'POST', body: payload }),

  getNotifications: (unreadOnly = false, page = 0, size = 20) =>
    apiRequest(`/api/notifications?unreadOnly=${unreadOnly}&page=${page}&size=${size}`),

  getUnreadCount: () => apiRequest('/api/notifications/unread-count'),

  markRead: (id) => apiRequest(`/api/notifications/${id}/read`, { method: 'PATCH' }),

  markAllRead: () => apiRequest('/api/notifications/read-all', { method: 'PATCH' }),
};