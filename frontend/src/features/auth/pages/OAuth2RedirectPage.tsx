import { useEffect } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useAuthStore } from '../store/authStore';

export default function OAuth2RedirectPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const setOAuthTokens = useAuthStore((state) => state.setOAuthTokens);

  useEffect(() => {
    const accessToken = searchParams.get('token');
    const refreshToken = searchParams.get('refreshToken');
    const firstName = searchParams.get('firstName');
    const lastName = searchParams.get('lastName');
    const greetingName = searchParams.get('name')
      || [firstName, lastName].filter(Boolean).join(' ');

    if (!accessToken || !refreshToken || !greetingName) {
      navigate('/login?error=oauth2', { replace: true });
      return;
    }

    setOAuthTokens(accessToken, refreshToken, greetingName);
    navigate('/dashboard', { replace: true });
  }, [navigate, searchParams, setOAuthTokens]);

  return <p role="status">Completing Google sign-in...</p>;
}
