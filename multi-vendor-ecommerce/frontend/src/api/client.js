export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080').replace(/\/+$/, '');
const AUTH_STORAGE_KEY = 'ecommerce_auth';

export function getStoredAuth() {
  try {
    const raw = localStorage.getItem(AUTH_STORAGE_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function setStoredAuth(auth) {
  if (!auth) {
    localStorage.removeItem(AUTH_STORAGE_KEY);
    return;
  }
  localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(auth));
}

let refreshPromise = null;

async function refreshAccessToken() {
  const current = getStoredAuth();
  if (!current?.refreshToken) return null;

  if (!refreshPromise) {
    refreshPromise = fetch(`${API_BASE_URL}/api/auth/refresh`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken: current.refreshToken }),
    })
      .then(async (res) => {
        if (!res.ok) throw new Error('Refresh failed');
        const nextAuth = await res.json();
        setStoredAuth(nextAuth);
        window.dispatchEvent(new CustomEvent('auth:updated', { detail: nextAuth }));
        return nextAuth;
      })
      .catch(() => {
        setStoredAuth(null);
        window.dispatchEvent(new CustomEvent('auth:logout'));
        return null;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }

  return refreshPromise;
}

export async function apiRequest(path, { method = 'GET', body, headers = {}, auth = true, retry = true } = {}) {
  const finalHeaders = { Accept: 'application/json', ...headers };

  if (body !== undefined && !(body instanceof FormData)) {
    finalHeaders['Content-Type'] = 'application/json';
  }

  if (auth) {
    const stored = getStoredAuth();
    if (stored?.accessToken) {
      finalHeaders.Authorization = `Bearer ${stored.accessToken}`;
    }
  }

  const res = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers: finalHeaders,
    body: body === undefined ? undefined : body instanceof FormData ? body : JSON.stringify(body),
  });

  if (res.status === 401 && auth && retry && !path.startsWith('/api/auth/')) {
    const refreshed = await refreshAccessToken();
    if (refreshed?.accessToken) {
      return apiRequest(path, { method, body, headers, auth, retry: false });
    }
  }

  const text = await res.text();
  const data = text ? JSON.parse(text) : null;

  if (!res.ok) {
    const fieldMap = data?.validationErrors || data?.fieldErrors;
    const fieldMsg = fieldMap ? Object.values(fieldMap).join(', ') : '';
    const err = new Error(fieldMsg || data?.message || `Request failed (${res.status})`);
    err.status = res.status;
    err.data = data;
    throw err;
  }

  return data;
}