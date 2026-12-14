import { useEffect, useRef } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { authApi } from '../api/authApi';
import { useAuthStore } from '../store/authStore';

export default function OAuth2RedirectPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const setAuth = useAuthStore((state) => state.setAuth);
  // The code works only once, and StrictMode runs effects twice in development.
  const started = useRef(false);

  useEffect(() => {
    if (started.current) return;
    started.current = true;

    const code = searchParams.get('code');
    if (!code) {
      navigate('/login?error=oauth2', { replace: true });
      return;
    }

    authApi
      .exchangeOAuth2Code(code)
      .then(({ data }) => {
        setAuth(data);
        navigate('/dashboard', { replace: true });
      })
      .catch(() => navigate('/login?error=oauth2', { replace: true }));
  }, [navigate, searchParams, setAuth]);

  return <p role="status">Completing Google sign-in...</p>;
}
