import api from "./axios";

export interface SettingsUser {
  id: number;
  fullName: string;
  email: string;
  role: string;
  createdAt: string;
}

export interface UpdateProfileRequest {
  fullName: string;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export const getMyProfile = async (): Promise<SettingsUser> => {
  const response = await api.get("/users/me");
  return response.data;
};

export const updateMyProfile = async (
  request: UpdateProfileRequest
): Promise<SettingsUser> => {
  const response = await api.put("/users/me", request);
  return response.data;
};

export const changeMyPassword = async (
  request: ChangePasswordRequest
): Promise<void> => {
  await api.put("/users/me/password", request);
};