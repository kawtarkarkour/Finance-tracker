import { apiClient } from '../../../lib/apiClient';
import type {
  AuthResponse,
  ChangePasswordRequest,
  LoginRequest,
  RefreshTokenRequest,
  RegisterRequest,
  UpdateProfileRequest,
  User,
} from '../../../types/auth';

export const authApi = {
  register: (payload: RegisterRequest) =>
    apiClient.post('/auth/register', payload),

  login: (payload: LoginRequest) =>
    apiClient.post<AuthResponse>('/auth/login', payload),

  me: () => apiClient.get<User>('/auth/me'),

  updateProfile: (payload: UpdateProfileRequest) =>
    apiClient.patch<User>('/auth/profile', payload),

  changePassword: (payload: ChangePasswordRequest) =>
    apiClient.post<{ success: boolean; message: string }>('/auth/change-password', payload),

  refreshToken: (payload: RefreshTokenRequest) =>
    apiClient.post<AuthResponse>('/auth/refresh-token', payload),

  logout: () => apiClient.post('/auth/logout'),

  forgotPassword: (email: string) =>
    apiClient.post('/auth/forgot-password', { email }),

  resetPassword: (token: string, password: string, confirmPassword: string) =>
    apiClient.post('/auth/reset-password', {
      token,
      newPassword: password,
      confirmPassword,
    }),

  verifyEmail: (token: string) => apiClient.get(`/auth/verify-email?token=${token}`),
};
