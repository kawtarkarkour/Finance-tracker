import axios, { type InternalAxiosRequestConfig } from 'axios';
import { env } from '../config/env';
import { useAuthStore } from '../features/auth/store/authStore';
import type { AuthResponse } from '../types/auth';

const baseURL = `${env.apiUrl}/api/v1`;

// A 401 from these means bad input, not an expired session.
const PUBLIC_AUTH_PATHS = [
  '/auth/login',
  '/auth/register',
  '/auth/refresh-token',
  '/auth/oauth2/exchange',
];

type RetriableRequest = InternalAxiosRequestConfig & { _retried?: boolean };

export const apiClient = axios.create({
  baseURL,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  const token = useAuthStore.getState().accessToken;

  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

// Shared so that parallel 401s trigger a single refresh: each refresh token works only once.
let refreshing: Promise<void> | null = null;

async function refreshSession(failedAuthorization: unknown) {
  // Another tab may already have refreshed the tokens.
  await useAuthStore.persist.rehydrate();
  const { accessToken, refreshToken, setAuth } = useAuthStore.getState();

  if (accessToken && failedAuthorization !== `Bearer ${accessToken}`) return;
  if (!refreshToken) throw new Error('No refresh token');

  // Plain axios, so this call does not go through the interceptors.
  const { data } = await axios.post<AuthResponse>(`${baseURL}/auth/refresh-token`, {
    refreshToken,
  });
  setAuth(data);
}

function endSession() {
  useAuthStore.getState().clearAuth();
  if (window.location.pathname !== '/login') {
    window.location.assign('/login');
  }
}

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const request = error.config as RetriableRequest | undefined;

    if (
      error.response?.status !== 401 ||
      !request ||
      request._retried ||
      PUBLIC_AUTH_PATHS.includes(request.url ?? '')
    ) {
      return Promise.reject(error);
    }

    request._retried = true;

    try {
      refreshing ??= refreshSession(request.headers.Authorization).finally(() => {
        refreshing = null;
      });
      await refreshing;
    } catch (refreshError) {
      // Keep the session on a network or server error; end it only if the token is refused.
      const status = axios.isAxiosError(refreshError) ? refreshError.response?.status : undefined;
      if (!axios.isAxiosError(refreshError) || status === 400 || status === 401) {
        endSession();
      }
      return Promise.reject(error);
    }

    return apiClient(request);
  },
);
