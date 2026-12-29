import { useEffect, useState } from 'react';
import { authApi } from '../api/authApi';

export default function SocialAuthButtons({ actionLabel = 'Continue', onError }) {
  const [providers, setProviders] = useState({ google: true });

  useEffect(() => {
    authApi.getOAuthProviders().then(setProviders).catch(() => {});
  }, []);

  const handleGoogleLogin = () => {
    if (providers.google === false) {
      onError?.(
        'Google OAuth is not configured on the server yet. Add GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET in .env to enable it.'
      );
      return;
    }
    window.location.href = authApi.getOAuthLoginUrl('google');
  };

  return (
    <div className="space-y-3">
      <div className="flex items-center gap-3 text-xs text-slate-400">
        <div className="h-px flex-1 bg-slate-200" />
        <span>OR</span>
        <div className="h-px flex-1 bg-slate-200" />
      </div>

      <button
        type="button"
        onClick={handleGoogleLogin}
        className="flex w-full items-center justify-center gap-2.5 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 shadow-xs transition hover:bg-slate-50 hover:border-slate-400"
      >
        <svg className="h-4 w-4" viewBox="0 0 24 24" aria-hidden="true">
          <path fill="#EA4335" d="M12 10.2v3.9h5.4c-.2 1.2-1.5 3.6-5.4 3.6-3.2 0-5.9-2.7-5.9-6s2.7-6 5.9-6c1.9 0 3.1.8 3.8 1.5l2.6-2.5C16.7 3.1 14.6 2.2 12 2.2 6.6 2.2 2.2 6.6 2.2 12s4.4 9.8 9.8 9.8c5.7 0 9.4-4 9.4-9.6 0-.6-.1-1.1-.2-1.6H12z" />
        </svg>
        <span>{actionLabel} with Google</span>
      </button>
    </div>
  );
}
