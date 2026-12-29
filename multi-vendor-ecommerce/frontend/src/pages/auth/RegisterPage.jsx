import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import OtpVerificationForm from '../../components/OtpVerificationForm';
import SocialAuthButtons from '../../components/SocialAuthButtons';
import { useAuth } from '../../context/AuthContext';

export default function RegisterPage() {
  const { register, verifyOtp, resendOtp } = useAuth();
  const navigate = useNavigate();

  const [form, setForm] = useState({ firstName: '', lastName: '', email: '', password: '' });
  const [challenge, setChallenge] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await register(form);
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
    await verifyOtp(challengeToken, otp);
    navigate('/', { replace: true });
  };

  const handleResend = async (challengeToken) => {
    const next = await resendOtp(challengeToken);
    setChallenge(next);
    return next;
  };

  return (
    <div className="mx-auto mt-10 max-w-md rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
      <h1 className="text-2xl font-bold text-slate-900">
        {challenge ? 'Verify Your Email' : 'Create your account'}
      </h1>
      <p className="mt-1 text-sm text-slate-500">
        {challenge
          ? 'Verify your email once with the 6-digit OTP to activate your account.'
          : 'Shop across brands or apply to become a seller.'}
      </p>

      {error && !challenge && (
        <div className="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">
          {error}
        </div>
      )}

      {!challenge ? (
        <>
          <form onSubmit={handleSubmit} className="mt-6 space-y-4">
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-sm font-medium text-slate-700">First Name</label>
                <input
                  required
                  value={form.firstName}
                  onChange={(e) => setForm({ ...form, firstName: e.target.value })}
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-sm font-medium text-slate-700">Last Name</label>
                <input
                  required
                  value={form.lastName}
                  onChange={(e) => setForm({ ...form, lastName: e.target.value })}
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                />
              </div>
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700">Email</label>
              <input
                type="email"
                required
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
                placeholder="you@example.com"
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700">Password (min 8 chars)</label>
              <input
                type="password"
                minLength={8}
                required
                value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })}
                placeholder="••••••••"
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
              />
            </div>
            <button
              disabled={loading}
              className="w-full rounded-lg bg-indigo-600 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
            >
              {loading ? 'Sending verification OTP...' : 'Continue & Verify Email'}
            </button>
          </form>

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
