import { apiClient } from '@/lib/api-client';
import type {
  ChangePasswordRequest,
  UpdateProfileRequest,
  UserProfile,
} from '@/types/domain';

export const usersApi = {
  getMe: async (): Promise<UserProfile> => {
    const { data } = await apiClient.get<UserProfile>('/users/me');
    return data;
  },

  updateMe: async (payload: UpdateProfileRequest): Promise<UserProfile> => {
    const { data } = await apiClient.patch<UserProfile>('/users/me', payload);
    return data;
  },

  changePassword: async (
    payload: ChangePasswordRequest,
  ): Promise<UserProfile> => {
    const { data } = await apiClient.patch<UserProfile>(
      '/users/me/change-password',
      payload,
    );
    return data;
  },
};
