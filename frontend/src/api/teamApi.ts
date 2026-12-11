import api from "./axios";

export interface OrganizationMember {
  id: number | null;
  userId: number;
  fullName: string;
  email: string;
  role: string;
  joinedAt: string | null;
}

export interface AddMemberRequest {
  email: string;
  role: string;
}

export const getOrganizationMembers = async (
  organizationId: number
): Promise<OrganizationMember[]> => {
  const response = await api.get(
    `/organizations/${organizationId}/members`
  );

  return response.data;
};

export const addOrganizationMember = async (
  organizationId: number,
  request: AddMemberRequest
): Promise<OrganizationMember> => {
  const response = await api.post(
    `/organizations/${organizationId}/members`,
    request
  );

  return response.data;
};
