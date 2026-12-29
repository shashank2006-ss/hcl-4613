import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';

export default function OAuthCallbackPage() {
  const [searchParams] = useSearchParams();
  const { completeOAuthLogin } = useAuth();
  const navigate = useNavigate();
  const handledRef = useRef(false);

  const initialError = searchParams.get('error');
  const code = searchParams.get('code');
  const [error, setError] = useState(
    initialError || (!code ? 'Missing OAuth authorization code.' : '')
  );

  useEffect(() => {
    if (handledRef.current || initialError || !code) return;
    handledRef.current = true;

    completeOAuthLogin(code)
      .then((data) => {
        if (data.roles?.includes('ROLE_ADMIN')) {
          navigate('/admin', { replace: true });
        } else if (data.roles?.includes('ROLE_VENDOR')) {
          navigate('/vendor', { replace: true });
        } else {
          navigate('/', { replace: true });
        }
      })
      .catch((err) => setError(err.message));
  }, [code, initialError, completeOAuthLogin, navigate]);

  return (
    <div className="mx-auto mt-16 max-w-md rounded-2xl border border-slate-200 bg-white p-8 text-center shadow-sm">
      {error ? (
        <>
          <h1 className="text-xl font-bold text-red-600">Social Sign-In Failed</h1>
          <p className="mt-2 text-sm text-slate-600">{error}</p>
          <Link
            to="/login"
            className="mt-6 inline-block rounded-lg bg-indigo-600 px-5 py-2 text-sm font-semibold text-white"
          >
            Back to Login
          </Link>
        </>
      ) : (
        <p className="text-sm font-medium text-slate-600">Completing sign-in...</p>
      )}
    </div>
  );
}
