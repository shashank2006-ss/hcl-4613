import { useState } from 'react';
import { MessageSquare, ShieldCheck } from 'lucide-react';

export default function OtpVerificationForm({
  challenge,
  submitLabel = 'Verify & Continue',
  onVerify,
  onResend,
  onBack,
  backLabel = 'Change number',
}) {
  const [otp, setOtp] = useState('');
  const [loading, setLoading] = useState(false);
  const [resending, setResending] = useState(false);
  const [error, setError] = useState('');
  const destination = challenge.phoneNumber || challenge.email || 'your number';
  const [info, setInfo] = useState(
    `We sent a 6-digit verification code to ${destination}.`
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
      setInfo(`A new 6-digit code was sent to ${next.phoneNumber || next.email || destination}.`);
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
        <div className="flex items-start gap-2.5 rounded-xl border border-indigo-200 bg-indigo-50 px-4 py-3 text-sm text-indigo-900">
          <MessageSquare className="mt-0.5 h-4 w-4 shrink-0 text-indigo-600" />
          <span>{info}</span>
        </div>
      )}

      {devPreview && (
        <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-amber-200 bg-amber-50 px-4 py-2.5 text-xs text-amber-900">
          <div>
            <strong>Demo SMS OTP:</strong>{' '}
            <code className="rounded bg-amber-100 px-1.5 py-0.5 text-sm font-bold tracking-wider">
              {devPreview}
            </code>
          </div>
          <button
            type="button"
            onClick={() => setOtp(devPreview)}
            className="rounded-lg bg-amber-200/80 px-2.5 py-1 text-xs font-semibold text-amber-950 hover:bg-amber-300"
          >
            Auto-fill
          </button>
        </div>
      )}

      {error && (
        <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700">
          {error}
        </div>
      )}

      <div>
        <label className="block text-sm font-medium text-slate-700">6-Digit OTP</label>
        <div className="relative mt-1">
          <ShieldCheck className="absolute left-3 top-3 h-4 w-4 text-slate-400" />
          <input
            type="text"
            inputMode="numeric"
            maxLength={6}
            pattern="\d{6}"
            required
            autoFocus
            value={otp}
            onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
            placeholder="••••••"
            className="w-full rounded-xl border border-slate-300 py-2.5 pl-9 pr-3 text-center text-lg font-bold tracking-[0.4em] focus:border-indigo-500 focus:outline-none"
          />
        </div>
      </div>

      <button
        disabled={loading || otp.length !== 6}
        className="w-full rounded-xl bg-indigo-600 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-700 disabled:opacity-50"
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
          {backLabel}
        </button>
      </div>
    </form>
  );
}
