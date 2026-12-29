import { createContext, useContext, useEffect, useState } from 'react';
import { authApi } from '../api/authApi';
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
    return data;
  };

  const login = async (email, password) => {
    const res = await authApi.login({ email, password });
    if (!res.otpRequired && res.auth) {
      applySession(res.auth);
    }
    return res;
  };

  const requestLoginOtp = (email) => authApi.requestLoginOtp(email);

  const register = async (form) => {
    const res = await authApi.register(form);
    if (!res.otpRequired && res.auth) {
      applySession(res.auth);
    }
    return res;
  };

  const verifyOtp = async (challengeToken, otp) => {
    const data = await authApi.verifyOtp(challengeToken, otp);
    return applySession(data);
  };

  const resendOtp = (challengeToken) => authApi.resendOtp(challengeToken);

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
    try {
      if (auth?.refreshToken) {
        await authApi.logout(auth.refreshToken);
      }
    } catch {
      // Ignore logout API errors and clear local session anyway
    } finally {
      setStoredAuth(null);
      setAuth(null);
    }
  };

  const roles = auth?.roles || [];
  const hasRole = (role) => roles.includes(role);

  return (
    <AuthContext.Provider
      value={{
        auth,
        user: auth ? { id: auth.userId, email: auth.email, roles } : null,
        isAuthenticated: Boolean(auth?.accessToken),
        hasRole,
        login,
        requestLoginOtp,
        register,
        verifyOtp,
        resendOtp,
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
