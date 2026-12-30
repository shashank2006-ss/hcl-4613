import { API_BASE_URL, apiRequest } from './client';

export const authApi = {
  login: (credentials) =>
    apiRequest('/api/auth/login', { method: 'POST', body: credentials, auth: false }),

  requestLoginOtp: (email) =>
    apiRequest('/api/auth/login-otp', { method: 'POST', body: { email }, auth: false }),

  verifyOtp: (challengeToken, otp) =>
    apiRequest('/api/auth/verify-otp', {
      method: 'POST',
      body: { challengeToken, otp },
      auth: false,
    }),

  resendOtp: (challengeToken) =>
    apiRequest('/api/auth/resend-otp', {
      method: 'POST',
      body: { challengeToken },
      auth: false,
    }),

  sendPhoneOtp: (phoneNumber) =>
    apiRequest('/api/auth/phone/send-otp', {
      method: 'POST',
      body: { phoneNumber },
      auth: false,
    }),

  verifyPhoneOtp: (challengeToken, otp) =>
    apiRequest('/api/auth/phone/verify-otp', {
      method: 'POST',
      body: { challengeToken, otp },
      auth: false,
    }),

  resendPhoneOtp: (challengeToken) =>
    apiRequest('/api/auth/phone/resend-otp', {
      method: 'POST',
      body: { challengeToken },
      auth: false,
    }),

  register: (payload) =>
    apiRequest('/api/auth/register', { method: 'POST', body: payload, auth: false }),

  forgotPassword: (email) =>
    apiRequest('/api/auth/forgot-password', {
      method: 'POST',
      body: { email },
      auth: false,
    }),

  resetPassword: (email, otp, newPassword) =>
    apiRequest('/api/auth/reset-password', {
      method: 'POST',
      body: { email, otp, newPassword },
      auth: false,
    }),

  exchangeOAuthCode: (code) =>
    apiRequest('/api/auth/oauth2/exchange', {
      method: 'POST',
      body: { code },
      auth: false,
    }),

  getOAuthProviders: () =>
    apiRequest('/api/auth/oauth2/providers', { auth: false }),

  getOAuthLoginUrl: (provider) => `${API_BASE_URL}/oauth2/authorization/${provider}`,

  refresh: (refreshToken) =>
    apiRequest('/api/auth/refresh', { method: 'POST', body: { refreshToken }, auth: false }),

  logout: (refreshToken) =>
    apiRequest('/api/auth/logout', { method: 'POST', body: { refreshToken }, auth: false }),
};
