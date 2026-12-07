import { apiClient } from '@/lib/api-client';
import type { AuthUser } from '@/stores/authStore';

export interface LoginPayload {
  usernameOrEmail: string;
  password: string;
}

export interface RegisterPayload {
  username: string;
  email: string;
  password: string;
  fullName?: string;
  phoneNumber?: string;
  defaultCurrency?: string;
  language?: string;
  timezone?: string;
}

export interface AuthTokenResponse {
  tokenType?: string;
  accessToken: string;
  refreshToken: string;
  user: AuthUser;
}

export const authApi = {
  login: async (payload: LoginPayload): Promise<AuthTokenResponse> => {
    const { data } = await apiClient.post<AuthTokenResponse>(
      '/auth/login',
      payload,
    );
    return data;
  },
  register: async (payload: RegisterPayload): Promise<AuthUser> => {
    const { data } = await apiClient.post<AuthUser>('/auth/register', payload);
    return data;
  },
  logout: async (refreshToken: string): Promise<void> => {
    await apiClient.post('/auth/logout', { refreshToken });
  },
};
