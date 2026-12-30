import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Lock, Mail, Phone, ShieldCheck } from 'lucide-react';
import OtpVerificationForm from '../../components/OtpVerificationForm';
import SocialAuthButtons from '../../components/SocialAuthButtons';
import { useAuth } from '../../context/AuthContext';

export default function LoginPage() {
  const {
    login,
    requestLoginOtp,
    verifyOtp,
    resendOtp,
    sendPhoneOtp,
    verifyPhoneOtp,
    resendPhoneOtp,
  } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [mode, setMode] = useState('password'); // 'password' | 'emailOtp' | 'phone'
  const [phoneNumber, setPhoneNumber] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [challenge, setChallenge] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const isPhoneChallenge = challenge?.purpose === 'PHONE_LOGIN';

  const redirectAfterLogin = (data) => {
    const roles = data.roles || [];
    const from = location.state?.from;
    const canVisitFrom =
      from &&
      (!from.startsWith('/admin') || roles.includes('ROLE_ADMIN')) &&
      (!from.startsWith('/vendor') || roles.includes('ROLE_VENDOR') || from === '/vendor/apply');

    if (canVisitFrom) {
      navigate(from, { replace: true });
    } else if (roles.includes('ROLE_ADMIN')) {
      navigate('/admin', { replace: true });
    } else if (roles.includes('ROLE_VENDOR')) {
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
      setChallenge(res);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleSendEmailOtp = async (e) => {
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

  const handleSendPhoneOtp = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await sendPhoneOtp(phoneNumber);
      setChallenge(res);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtp = async (challengeToken, otp) => {
    const authData = isPhoneChallenge
      ? await verifyPhoneOtp(challengeToken, otp)
      : await verifyOtp(challengeToken, otp);
    redirectAfterLogin(authData);
  };

  const handleResendOtp = async (challengeToken) => {
    const next = isPhoneChallenge
      ? await resendPhoneOtp(challengeToken)
      : await resendOtp(challengeToken);
    setChallenge(next);
    return next;
  };

  return (
    <div className="mx-auto mt-8 max-w-md rounded-3xl border border-slate-200 bg-white p-8 shadow-sm">
      <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-indigo-600">
        <ShieldCheck className="h-4 w-4" />
        <span>Fast &amp; Secure Sign In</span>
      </div>
      <h1 className="mt-2 text-2xl font-bold text-slate-900">
        {challenge
          ? isPhoneChallenge
            ? 'Verify Your Mobile Number'
            : challenge.purpose === 'REGISTER'
              ? 'Verify Your Email'
              : 'Enter Email Login OTP'
          : 'Welcome to MarketHub'}
      </h1>
      <p className="mt-1 text-sm text-slate-500">
        {challenge
          ? isPhoneChallenge
            ? 'Enter the 6-digit OTP sent to your phone to continue.'
            : 'Enter the 6-digit OTP sent to your email inbox.'
          : 'Sign in with password, Email OTP, Phone OTP, or Google.'}
      </p>

      {error && !challenge && (
        <div className="mt-4 rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">
          {error}
        </div>
      )}

      {!challenge ? (
        <>
          <div className="mt-5 grid grid-cols-3 rounded-xl bg-slate-100 p-1 text-xs font-semibold">
            <button
              type="button"
              onClick={() => {
                setMode('password');
                setError('');
              }}
              className={`rounded-lg py-2.5 transition ${
                mode === 'password' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              Password
            </button>
            <button
              type="button"
              onClick={() => {
                setMode('emailOtp');
                setError('');
              }}
              className={`rounded-lg py-2.5 transition ${
                mode === 'emailOtp' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              Email OTP
            </button>
            <button
              type="button"
              onClick={() => {
                setMode('phone');
                setError('');
              }}
              className={`rounded-lg py-2.5 transition ${
                mode === 'phone' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              Phone OTP
            </button>
          </div>

          {mode === 'password' && (
            <form onSubmit={handlePasswordLogin} className="mt-5 space-y-4">
              <div>
                <label className="block text-sm font-medium text-slate-700">Email</label>
                <div className="relative mt-1">
                  <Mail className="absolute left-3 top-3 h-4 w-4 text-slate-400" />
                  <input
                    type="email"
                    required
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="you@example.com"
                    className="w-full rounded-xl border border-slate-300 py-2.5 pl-9 pr-3 text-sm focus:border-indigo-500 focus:outline-none"
                  />
                </div>
              </div>
              <div>
                <div className="flex items-center justify-between">
                  <label className="block text-sm font-medium text-slate-700">Password</label>
                  <Link to="/forgot-password" className="text-xs font-semibold text-indigo-600 hover:underline">
                    Forgot password?
                  </Link>
                </div>
                <div className="relative mt-1">
                  <Lock className="absolute left-3 top-3 h-4 w-4 text-slate-400" />
                  <input
                    type="password"
                    required
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="••••••••"
                    className="w-full rounded-xl border border-slate-300 py-2.5 pl-9 pr-3 text-sm focus:border-indigo-500 focus:outline-none"
                  />
                </div>
              </div>
              <button
                disabled={loading}
                className="w-full rounded-xl bg-indigo-600 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-700 disabled:opacity-50"
              >
                {loading ? 'Signing in...' : 'Sign In'}
              </button>
            </form>
          )}

          {mode === 'emailOtp' && (
            <form onSubmit={handleSendEmailOtp} className="mt-5 space-y-4">
              <div>
                <label className="block text-sm font-medium text-slate-700">Registered Email</label>
                <div className="relative mt-1">
                  <Mail className="absolute left-3 top-3 h-4 w-4 text-slate-400" />
                  <input
                    type="email"
                    required
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="you@gmail.com"
                    className="w-full rounded-xl border border-slate-300 py-2.5 pl-9 pr-3 text-sm focus:border-indigo-500 focus:outline-none"
                  />
                </div>
              </div>
              <button
                disabled={loading}
                className="w-full rounded-xl bg-indigo-600 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-700 disabled:opacity-50"
              >
                {loading ? 'Sending Email OTP...' : 'Send 6-Digit Email OTP'}
              </button>
            </form>
          )}

          {mode === 'phone' && (
            <form onSubmit={handleSendPhoneOtp} className="mt-5 space-y-4">
              <div>
                <label className="block text-sm font-medium text-slate-700">Mobile Number</label>
                <div className="relative mt-1 flex items-center">
                  <span className="inline-flex items-center gap-1 rounded-l-xl border border-r-0 border-slate-300 bg-slate-50 px-3 py-2.5 text-sm font-semibold text-slate-600">
                    <Phone className="h-3.5 w-3.5 text-indigo-600" />
                    +91
                  </span>
                  <input
                    type="tel"
                    required
                    value={phoneNumber}
                    onChange={(e) => setPhoneNumber(e.target.value)}
                    placeholder="9876543210"
                    className="w-full rounded-r-xl border border-slate-300 px-3 py-2.5 text-sm focus:border-indigo-500 focus:outline-none"
                  />
                </div>
                <p className="mt-1.5 text-xs text-slate-500">
                  New to MarketHub? Entering a new number automatically creates your shopper account.
                </p>
              </div>
              <button
                disabled={loading}
                className="w-full rounded-xl bg-indigo-600 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-700 disabled:opacity-50"
              >
                {loading ? 'Sending OTP...' : 'Send 6-Digit OTP'}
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
          backLabel={isPhoneChallenge ? 'Change mobile number' : 'Change login method'}
        />
      )}

      <p className="mt-6 text-center text-sm text-slate-600">
        Want to create an account with your name &amp; email?{' '}
        <Link to="/register" className="font-semibold text-indigo-600 hover:underline">
          Sign up
        </Link>
      </p>
    </div>
  );
}
