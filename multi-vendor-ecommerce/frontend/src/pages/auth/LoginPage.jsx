import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import OtpVerificationForm from '../../components/OtpVerificationForm';
import SocialAuthButtons from '../../components/SocialAuthButtons';
import { useAuth } from '../../context/AuthContext';

export default function LoginPage() {
  const { login, requestLoginOtp, verifyOtp, resendOtp } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [mode, setMode] = useState('password'); // 'password' | 'otp'
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [challenge, setChallenge] = useState(null);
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

  const handlePasswordLogin = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await login(email, password);
      if (!res.otpRequired && res.auth) {
        redirectAfterLogin(res.auth);
        return;
      }
      // First-time verification if account wasn't verified during signup
      setChallenge(res);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleSendLoginOtp = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await requestLoginOtp(email);
      setChallenge(res);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtp = async (challengeToken, otp) => {
    const authData = await verifyOtp(challengeToken, otp);
    redirectAfterLogin(authData);
  };

  const handleResendOtp = async (challengeToken) => {
    const next = await resendOtp(challengeToken);
    setChallenge(next);
    return next;
  };

  return (
    <div className="mx-auto mt-10 max-w-md rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
      <h1 className="text-2xl font-bold text-slate-900">
        {challenge
          ? challenge.purpose === 'REGISTER'
            ? 'Verify Your Email'
            : 'Enter Login OTP'
          : 'Sign in to MarketHub'}
      </h1>
      <p className="mt-1 text-sm text-slate-500">
        {challenge
          ? 'Enter the 6-digit code sent to your email.'
          : 'Access your orders, storefront, or vendor hub.'}
      </p>

      {error && !challenge && (
        <div className="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">
          {error}
        </div>
      )}

      {!challenge ? (
        <>
          <div className="mt-5 grid grid-cols-2 rounded-lg bg-slate-100 p-1 text-xs font-semibold">
            <button
              type="button"
              onClick={() => {
                setMode('password');
                setError('');
              }}
              className={`rounded-md py-2 transition ${
                mode === 'password' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600'
              }`}
            >
              Password
            </button>
            <button
              type="button"
              onClick={() => {
                setMode('otp');
                setError('');
              }}
              className={`rounded-md py-2 transition ${
                mode === 'otp' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600'
              }`}
            >
              Email OTP
            </button>
          </div>

          {mode === 'password' ? (
            <form onSubmit={handlePasswordLogin} className="mt-5 space-y-4">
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
                {loading ? 'Signing in...' : 'Sign In'}
              </button>
            </form>
          ) : (
            <form onSubmit={handleSendLoginOtp} className="mt-5 space-y-4">
              <div>
                <label className="block text-sm font-medium text-slate-700">Registered Email</label>
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="you@example.com"
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                />
              </div>
              <button
                disabled={loading}
                className="w-full rounded-lg bg-indigo-600 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
              >
                {loading ? 'Sending OTP...' : 'Send 6-Digit Login OTP'}
              </button>
            </form>
          )}

          <div className="mt-6">
            <SocialAuthButtons actionLabel="Continue" onError={setError} />
          </div>
        </>
      ) : (
        <OtpVerificationForm
          challenge={challenge}
          submitLabel="Verify & Sign In"
          onVerify={handleVerifyOtp}
          onResend={handleResendOtp}
          onBack={() => setChallenge(null)}
        />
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
