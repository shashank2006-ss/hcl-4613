import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Phone, UserPlus } from 'lucide-react';
import OtpVerificationForm from '../../components/OtpVerificationForm';
import SocialAuthButtons from '../../components/SocialAuthButtons';
import { useAuth } from '../../context/AuthContext';

export default function RegisterPage() {
  const { register, verifyOtp, resendOtp, sendPhoneOtp, verifyPhoneOtp, resendPhoneOtp } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState('email'); // 'email' | 'phone'
  const [phoneForm, setPhoneForm] = useState({ firstName: '', lastName: '', phoneNumber: '' });
  const [emailForm, setEmailForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    phoneNumber: '',
    password: '',
  });
  const [challenge, setChallenge] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const isPhoneChallenge = challenge?.purpose === 'PHONE_LOGIN';

  const handlePhoneRegister = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await sendPhoneOtp(phoneForm.phoneNumber);
      setChallenge(res);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleEmailRegister = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await register(emailForm);
      if (!res.otpRequired && res.auth) {
        navigate('/', { replace: true });
        return;
      }
      setChallenge(res);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleVerify = async (challengeToken, otp) => {
    if (isPhoneChallenge) {
      await verifyPhoneOtp(challengeToken, otp, {
        firstName: phoneForm.firstName,
        lastName: phoneForm.lastName,
      });
    } else {
      await verifyOtp(challengeToken, otp, {
        firstName: emailForm.firstName,
        lastName: emailForm.lastName,
        phone: emailForm.phoneNumber,
      });
    }
    navigate('/', { replace: true });
  };

  const handleResend = async (challengeToken) => {
    const next = isPhoneChallenge
      ? await resendPhoneOtp(challengeToken)
      : await resendOtp(challengeToken);
    setChallenge(next);
    return next;
  };

  return (
    <div className="mx-auto mt-8 max-w-md rounded-3xl border border-slate-200 bg-white p-8 shadow-sm">
      <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-indigo-600">
        <UserPlus className="h-4 w-4" />
        <span>Join MarketHub</span>
      </div>
      <h1 className="mt-2 text-2xl font-bold text-slate-900">
        {challenge
          ? isPhoneChallenge
            ? 'Verify Your Mobile Number'
            : 'Verify Your Email'
          : 'Create your account'}
      </h1>
      <p className="mt-1 text-sm text-slate-500">
        {challenge
          ? isPhoneChallenge
            ? 'Enter the 6-digit SMS code to finish setting up your profile.'
            : 'Enter the 6-digit OTP sent to your Gmail / email inbox to activate your account.'
          : 'Shop trusted products or apply to sell on MarketHub.'}
      </p>

      {error && !challenge && (
        <div className="mt-4 rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">
          {error}
        </div>
      )}

      {!challenge ? (
        <>
          <div className="mt-5 grid grid-cols-2 rounded-xl bg-slate-100 p-1 text-xs font-semibold">
            <button
              type="button"
              onClick={() => {
                setMode('email');
                setError('');
              }}
              className={`rounded-lg py-2.5 transition ${
                mode === 'email' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              Email &amp; Password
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
              Mobile OTP
            </button>
          </div>

          {mode === 'phone' ? (
            <form onSubmit={handlePhoneRegister} className="mt-5 space-y-4">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-sm font-medium text-slate-700">First Name</label>
                  <input
                    required
                    value={phoneForm.firstName}
                    onChange={(e) => setPhoneForm({ ...phoneForm, firstName: e.target.value })}
                    placeholder="Rahul"
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-slate-700">Last Name</label>
                  <input
                    required
                    value={phoneForm.lastName}
                    onChange={(e) => setPhoneForm({ ...phoneForm, lastName: e.target.value })}
                    placeholder="Sharma"
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                  />
                </div>
              </div>
              <div>
                <label className="block text-sm font-medium text-slate-700">Mobile Number</label>
                <div className="relative mt-1 flex items-center">
                  <span className="inline-flex items-center gap-1 rounded-l-xl border border-r-0 border-slate-300 bg-slate-50 px-3 py-2 text-sm font-semibold text-slate-600">
                    <Phone className="h-3.5 w-3.5 text-indigo-600" />
                    +91
                  </span>
                  <input
                    type="tel"
                    required
                    value={phoneForm.phoneNumber}
                    onChange={(e) => setPhoneForm({ ...phoneForm, phoneNumber: e.target.value })}
                    placeholder="9876543210"
                    className="w-full rounded-r-xl border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                  />
                </div>
              </div>
              <button
                disabled={loading}
                className="w-full rounded-xl bg-indigo-600 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-700 disabled:opacity-50"
              >
                {loading ? 'Sending OTP...' : 'Continue with Phone OTP'}
              </button>
            </form>
          ) : (
            <form onSubmit={handleEmailRegister} className="mt-5 space-y-4">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-sm font-medium text-slate-700">First Name</label>
                  <input
                    required
                    value={emailForm.firstName}
                    onChange={(e) => setEmailForm({ ...emailForm, firstName: e.target.value })}
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-slate-700">Last Name</label>
                  <input
                    required
                    value={emailForm.lastName}
                    onChange={(e) => setEmailForm({ ...emailForm, lastName: e.target.value })}
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                  />
                </div>
              </div>
              <div>
                <label className="block text-sm font-medium text-slate-700">Email</label>
                <input
                  type="email"
                  required
                  value={emailForm.email}
                  onChange={(e) => setEmailForm({ ...emailForm, email: e.target.value })}
                  placeholder="you@gmail.com"
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-sm font-medium text-slate-700">Mobile Number (optional)</label>
                <input
                  type="tel"
                  value={emailForm.phoneNumber}
                  onChange={(e) => setEmailForm({ ...emailForm, phoneNumber: e.target.value })}
                  placeholder="9876543210"
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-sm font-medium text-slate-700">Password (min 8 chars)</label>
                <input
                  type="password"
                  minLength={8}
                  required
                  value={emailForm.password}
                  onChange={(e) => setEmailForm({ ...emailForm, password: e.target.value })}
                  placeholder="••••••••"
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                />
              </div>
              <button
                disabled={loading}
                className="w-full rounded-xl bg-indigo-600 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-700 disabled:opacity-50"
              >
                {loading ? 'Sending Verification OTP...' : 'Continue & Verify Email'}
              </button>
            </form>
          )}

          <div className="mt-6">
            <SocialAuthButtons actionLabel="Sign up" onError={setError} />
          </div>
        </>
      ) : (
        <OtpVerificationForm
          challenge={challenge}
          submitLabel="Verify & Create Account"
          onVerify={handleVerify}
          onResend={handleResend}
          onBack={() => setChallenge(null)}
          backLabel={isPhoneChallenge ? 'Change mobile number' : 'Change email details'}
        />
      )}

      <p className="mt-6 text-center text-sm text-slate-600">
        Already have an account?{' '}
        <Link to="/login" className="font-semibold text-indigo-600 hover:underline">
          Sign in
        </Link>
      </p>
    </div>
  );
}
