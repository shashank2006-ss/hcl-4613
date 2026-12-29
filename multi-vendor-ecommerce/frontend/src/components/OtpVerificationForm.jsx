import { useState } from 'react';
import { ShieldCheck } from 'lucide-react';

export default function OtpVerificationForm({
  challenge,
  submitLabel = 'Verify & Continue',
  onVerify,
  onResend,
  onBack,
}) {
  const [otp, setOtp] = useState('');
  const [loading, setLoading] = useState(false);
  const [resending, setResending] = useState(false);
  const [error, setError] = useState('');
  const [info, setInfo] = useState(
    `We sent a 6-digit verification code to ${challenge.email || 'your email'}.`
  );
  const [devPreview, setDevPreview] = useState(challenge.devOtpPreview || '');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await onVerify(challenge.challengeToken, otp);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleResend = async () => {
    setError('');
    setResending(true);
    try {
      const next = await onResend(challenge.challengeToken);
      setInfo(`A new 6-digit code was sent to ${challenge.email || 'your email'}.`);
      setDevPreview(next.devOtpPreview || '');
    } catch (err) {
      setError(err.message);
    } finally {
      setResending(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="mt-6 space-y-4">
      {info && (
        <div className="rounded-lg border border-indigo-200 bg-indigo-50 px-4 py-2.5 text-sm text-indigo-800">
          {info}
        </div>
      )}

      {devPreview && (
        <div className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-2.5 text-xs text-amber-800">
          <strong>Dev Preview (SMTP not set):</strong> Your verification code is{' '}
          <code className="rounded bg-amber-100 px-1.5 py-0.5 text-sm font-bold">{devPreview}</code>
        </div>
      )}

      {error && (
        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">
          {error}
        </div>
      )}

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
        {loading ? 'Verifying...' : submitLabel}
      </button>

      <div className="flex items-center justify-between text-xs">
        <button
          type="button"
          disabled={resending}
          onClick={handleResend}
          className="font-semibold text-indigo-600 hover:underline disabled:opacity-50"
        >
          {resending ? 'Sending...' : 'Resend OTP'}
        </button>
        <button
          type="button"
          onClick={onBack}
          className="text-slate-500 hover:underline"
        >
          Change details
        </button>
      </div>
    </form>
  );
}
