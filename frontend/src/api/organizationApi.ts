
import api from "./axios";

export interface OrganizationRequest {
  name: string;
  description: string;
}

export interface Organization {
  id: number;
  name: string;
  description: string;
  createdBy: number;
  createdAt: string;
}

export const createOrganization = async (
  organization: OrganizationRequest
): Promise<Organization> => {
  const response = await api.post("/organizations", organization);
  return response.data;
};

export const getOrganizations = async (): Promise<Organization[]> => {
  const response = await api.get("/organizations");
  return response.data;
};
