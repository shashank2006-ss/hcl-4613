import { apiRequest } from './client';

const DEV_KEY_SECRET = 'dev_razorpay_key_secret_2026';

export async function signDevPayment(providerOrderId, providerPaymentId) {
  const enc = new TextEncoder();
  const key = await crypto.subtle.importKey(
    'raw',
    enc.encode(DEV_KEY_SECRET),
    { name: 'HMAC', hash: 'SHA-256' },
    false,
    ['sign']
  );
  const sigBuffer = await crypto.subtle.sign('HMAC', key, enc.encode(`${providerOrderId}|${providerPaymentId}`));
  return Array.from(new Uint8Array(sigBuffer))
    .map((b) => b.toString(16).padStart(2, '0'))
    .join('');
}

export const orderApi = {
  checkout: (addressId, paymentMethod = 'RAZORPAY', idempotencyKey = crypto.randomUUID()) =>
    apiRequest('/api/orders/checkout', {
      method: 'POST',
      headers: { 'Idempotency-Key': idempotencyKey },
      body: { addressId, paymentMethod },
    }),

  verifyPayment: (payload) =>
    apiRequest('/api/payments/verify', { method: 'POST', body: payload }),

  getMyOrders: (page = 0, size = 10) =>
    apiRequest(`/api/orders?page=${page}&size=${size}`),

  cancelOrder: (orderId) =>
    apiRequest(`/api/orders/${orderId}/cancel`, { method: 'PATCH' }),
};