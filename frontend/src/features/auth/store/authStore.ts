import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import type { AuthResponse, User } from '../../../types/auth';

type AuthState = {
  user: User | null;
  greetingName: string | null;
  accessToken: string | null;
  refreshToken: string | null;
  isAuthenticated: boolean;
  setAuth: (payload: AuthResponse) => void;
  setUser: (user: User) => void;
  setOAuthTokens: (accessToken: string, refreshToken: string, greetingName: string) => void;
  clearAuth: () => void;
};

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      user: null,
      greetingName: null,
      accessToken: null,
      refreshToken: null,
      isAuthenticated: false,
      setAuth: (payload) =>
        set({
          user: payload.user,
          greetingName: payload.user.firstName,
          accessToken: payload.accessToken,
          refreshToken: payload.refreshToken,
          isAuthenticated: true,
        }),
      setUser: (user) =>
        set({
          user,
          greetingName: user.firstName,
        }),
      setOAuthTokens: (accessToken, refreshToken, greetingName) =>
        set({
          user: null,
          greetingName,
          accessToken,
          refreshToken,
          isAuthenticated: true,
        }),
      clearAuth: () =>
        set({
          user: null,
          greetingName: null,
          accessToken: null,
          refreshToken: null,
          isAuthenticated: false,
        }),
    }),
    {
      name: 'finance-tracker-auth',
    },
  ),
);
