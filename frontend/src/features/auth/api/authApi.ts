import { apiClient } from '@/lib/api-client';

export interface LoginPayload {
  email: string;
  password: string;
}

export interface RegisterPayload {
  email: string;
  password: string;
  fullName: string;
}

export interface AuthTokenResponse {
  accessToken: string;
  refreshToken: string;
}

export const authApi = {
  login: async (payload: LoginPayload) => {
    const { data } = await apiClient.post<AuthTokenResponse>(
      '/auth/login',
      payload,
    );
    return data;
  },
  register: async (payload: RegisterPayload) => {
    const { data } = await apiClient.post<AuthTokenResponse>(
      '/auth/register',
      payload,
    );
    return data;
  },
  logout: async (refreshToken: string) => {
    await apiClient.post('/auth/logout', { refreshToken });
  },
};
