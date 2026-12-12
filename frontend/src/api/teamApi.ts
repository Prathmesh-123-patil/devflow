import api from "./axios";

export interface OrganizationMember {
  id: number | null;
  userId: number;
  fullName: string;
  email: string;
  role: string;
  joinedAt: string | null;
}

export interface InviteMemberRequest {
  email: string;
  role: string;
}

export interface OrganizationInvitation {
  id: number;
  organizationId: number;
  organizationName: string;
  invitedEmail: string;
  role: string;
  status: string;
  invitedByName: string;
  expiresAt: string;
  createdAt: string;
}

export const getOrganizationMembers = async (
  organizationId: number
): Promise<OrganizationMember[]> => {
  const response = await api.get(
    `/organizations/${organizationId}/members`
  );
  return response.data;
};

export const getPendingInvitations = async (
  organizationId: number
): Promise<OrganizationInvitation[]> => {
  const response = await api.get(
    `/organizations/${organizationId}/invitations`
  );
  return response.data;
};
export const inviteOrganizationMember = async (
  organizationId: number,
  request: InviteMemberRequest
): Promise<OrganizationInvitation> => {
  const response = await api.post(
    `/organizations/${organizationId}/invitations`,
    request
  );
  return response.data;
};

export const acceptOrganizationInvitation = async (
  token: string
): Promise<OrganizationInvitation> => {
  const response = await api.post("/invitations/accept", { token });
  return response.data;
};