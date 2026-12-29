import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { KeyRound, Mail, ShieldCheck } from 'lucide-react';
import { authApi } from '../../api/authApi';
import { useAuth } from '../../context/AuthContext';

export default function LoginPage() {
  const { login, verifyOtp, resendOtp } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [challengeToken, setChallengeToken] = useState('');
  const [otp, setOtp] = useState('');
  const [info, setInfo] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const redirectAfterLogin = (data) => {
    const from = location.state?.from;
    if (from) {
      navigate(from, { replace: true });
    } else if (data.roles?.includes('ROLE_ADMIN')) {
      navigate('/admin', { replace: true });
    } else if (data.roles?.includes('ROLE_VENDOR')) {
      navigate('/vendor', { replace: true });
    } else {
      navigate('/', { replace: true });
    }
  };

  const handlePasswordSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setInfo('');
    setLoading(true);
    try {
      const res = await login(email, password);
      if (!res.otpRequired && res.auth) {
        redirectAfterLogin(res.auth);
        return;
      }
      setChallengeToken(res.challengeToken);
      setInfo(`We sent a 6-digit verification code to ${res.email || email}.`);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleOtpSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const authData = await verifyOtp(challengeToken, otp);
      redirectAfterLogin(authData);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleResend = async () => {
    setError('');
    setInfo('');
    try {
      const res = await resendOtp(challengeToken);
      setChallengeToken(res.challengeToken);
      setInfo('A new 6-digit OTP has been sent to your email.');
    } catch (err) {
      setError(err.message);
    }
  };

  const handleSocialLogin = (provider) => {
    window.location.href = authApi.getOAuthLoginUrl(provider);
  };

  return (
    <div className="mx-auto mt-10 max-w-md rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
      <h1 className="text-2xl font-bold text-slate-900">
        {challengeToken ? 'Verify Login OTP' : 'Sign in to MarketHub'}
      </h1>
      <p className="mt-1 text-sm text-slate-500">
        {challengeToken
          ? 'Enter the 6-digit code sent to your email (check auth-service logs in dev).'
          : 'Access your orders, storefront, or vendor hub.'}
      </p>

      {info && (
        <div className="mt-4 rounded-lg border border-indigo-200 bg-indigo-50 px-4 py-2.5 text-sm text-indigo-800">
          {info}
        </div>
      )}
      {error && (
        <div className="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">
          {error}
        </div>
      )}

      {!challengeToken ? (
        <>
          <form onSubmit={handlePasswordSubmit} className="mt-6 space-y-4">
            <div>
              <label className="block text-sm font-medium text-slate-700">Email</label>
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="you@example.com"
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
              />
            </div>
            <div>
              <div className="flex items-center justify-between">
                <label className="block text-sm font-medium text-slate-700">Password</label>
                <Link to="/forgot-password" className="text-xs font-semibold text-indigo-600 hover:underline">
                  Forgot password?
                </Link>
              </div>
              <input
                type="password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
              />
            </div>
            <button
              disabled={loading}
              className="w-full rounded-lg bg-indigo-600 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
            >
              {loading ? 'Sending OTP...' : 'Continue'}
            </button>
          </form>

          <div className="my-6 flex items-center gap-3 text-xs text-slate-400">
            <div className="h-px flex-1 bg-slate-200" />
            <span>OR CONTINUE WITH</span>
            <div className="h-px flex-1 bg-slate-200" />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <button
              type="button"
              onClick={() => handleSocialLogin('google')}
              className="flex items-center justify-center gap-2 rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              <Mail className="h-4 w-4 text-red-500" />
              Google
            </button>
            <button
              type="button"
              onClick={() => handleSocialLogin('github')}
              className="flex items-center justify-center gap-2 rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              <KeyRound className="h-4 w-4 text-slate-800" />
              GitHub
            </button>
          </div>
        </>
      ) : (
        <form onSubmit={handleOtpSubmit} className="mt-6 space-y-4">
          <div>
            <label className="block text-sm font-medium text-slate-700">6-Digit OTP</label>
            <div className="relative mt-1">
              <ShieldCheck className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
              <input
                type="text"
                inputMode="numeric"
                maxLength={6}
                pattern="\d{6}"
                required
                value={otp}
                onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
                placeholder="123456"
                className="w-full rounded-lg border border-slate-300 py-2 pl-9 pr-3 text-center text-lg font-bold tracking-[0.4em] focus:border-indigo-500 focus:outline-none"
              />
            </div>
          </div>

          <button
            disabled={loading || otp.length !== 6}
            className="w-full rounded-lg bg-indigo-600 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
          >
            {loading ? 'Verifying...' : 'Verify & Sign In'}
          </button>

          <div className="flex items-center justify-between text-xs">
            <button
              type="button"
              onClick={handleResend}
              className="font-semibold text-indigo-600 hover:underline"
            >
              Resend OTP
            </button>
            <button
              type="button"
              onClick={() => {
                setChallengeToken('');
                setOtp('');
                setInfo('');
                setError('');
              }}
              className="text-slate-500 hover:underline"
            >
              Back to password
            </button>
          </div>
        </form>
      )}

      <p className="mt-6 text-center text-sm text-slate-600">
        New here?{' '}
        <Link to="/register" className="font-semibold text-indigo-600 hover:underline">
          Create an account
        </Link>
      </p>
    </div>
  );
}
