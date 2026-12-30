import { createContext, useContext, useEffect, useState } from 'react';
import { authApi } from '../api/authApi';
import { userApi } from '../api/userApi';
import { getStoredAuth, setStoredAuth } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(() => getStoredAuth());

  useEffect(() => {
    const onUpdated = (e) => setAuth(e.detail);
    const onLogout = () => setAuth(null);
    window.addEventListener('auth:updated', onUpdated);
    window.addEventListener('auth:logout', onLogout);
    return () => {
      window.removeEventListener('auth:updated', onUpdated);
      window.removeEventListener('auth:logout', onLogout);
    };
  }, []);

  const applySession = (data) => {
    setStoredAuth(data);
    setAuth(data);
    window.dispatchEvent(new Event('cart:updated'));
    return data;
  };

  const syncInitialProfile = async ({ firstName, lastName, phone }) => {
    if (!firstName?.trim() || !lastName?.trim()) return;
    try {
      await userApi.saveProfile({
        firstName: firstName.trim(),
        lastName: lastName.trim(),
        phone: phone?.trim() || '',
      });
    } catch {
      // Best-effort initial profile sync
    }
  };

  const login = async (email, password) => {
    const res = await authApi.login({ email, password });
    if (!res.otpRequired && res.auth) {
      applySession(res.auth);
    }
    return res;
  };

  const requestLoginOtp = (email) => authApi.requestLoginOtp(email);

  const verifyOtp = async (challengeToken, otp, profileHint) => {
    const data = await authApi.verifyOtp(challengeToken, otp);
    applySession(data);
    if (profileHint) {
      await syncInitialProfile({ ...profileHint, phone: profileHint.phone || data.phoneNumber });
    }
    return data;
  };

  const resendOtp = (challengeToken) => authApi.resendOtp(challengeToken);

  const sendPhoneOtp = (phoneNumber) => authApi.sendPhoneOtp(phoneNumber);

  const verifyPhoneOtp = async (challengeToken, otp, profileHint) => {
    const data = await authApi.verifyPhoneOtp(challengeToken, otp);
    applySession(data);
    if (profileHint) {
      await syncInitialProfile({ ...profileHint, phone: data.phoneNumber });
    }
    return data;
  };

  const resendPhoneOtp = (challengeToken) => authApi.resendPhoneOtp(challengeToken);

  const register = async (form) => {
    const res = await authApi.register(form);
    if (!res.otpRequired && res.auth) {
      applySession(res.auth);
      await syncInitialProfile({
        firstName: form.firstName,
        lastName: form.lastName,
        phone: form.phoneNumber || res.auth.phoneNumber,
      });
    }
    return res;
  };

  const completeOAuthLogin = async (code) => {
    const data = await authApi.exchangeOAuthCode(code);
    return applySession(data);
  };

  const refreshSession = async () => {
    if (!auth?.refreshToken) return null;
    const data = await authApi.refresh(auth.refreshToken);
    return applySession(data);
  };

  const logout = async () => {
    const refreshToken = auth?.refreshToken;
    setStoredAuth(null);
    setAuth(null);
    window.dispatchEvent(new Event('cart:updated'));
    if (refreshToken) {
      authApi.logout(refreshToken).catch(() => {
        // Ignore logout API errors since local session is already cleared
      });
    }
  };

  const roles = auth?.roles || [];
  const hasRole = (role) => roles.includes(role);
  const displayContact = auth?.phoneNumber || auth?.email || '';

  return (
    <AuthContext.Provider
      value={{
        auth,
        user: auth
          ? {
              id: auth.userId,
              email: auth.email,
              phoneNumber: auth.phoneNumber,
              displayContact,
              roles,
            }
          : null,
        isAuthenticated: Boolean(auth?.accessToken),
        hasRole,
        login,
        requestLoginOtp,
        verifyOtp,
        resendOtp,
        sendPhoneOtp,
        verifyPhoneOtp,
        resendPhoneOtp,
        register,
        completeOAuthLogin,
        refreshSession,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
