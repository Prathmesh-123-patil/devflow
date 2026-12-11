
import api from "./axios";

export interface Project {
  id: number;
  name: string;
  description: string;
  status: string;
  startDate: string;
  dueDate: string;
  organizationId: number;
  createdBy: number;
  createdAt: string;
}

export interface ProjectRequest {
  name: string;
  description: string;
  status: string;
  startDate: string;
  dueDate: string;
}

export interface Organization {
  id: number;
  name: string;
  description: string;
  createdBy: number;
  createdAt: string;
}

export const getOrganizations = async (): Promise<Organization[]> => {
  const response = await api.get("/organizations");
  return response.data;
};

export const getProjects = async (
  organizationId: number
): Promise<Project[]> => {
  const response = await api.get(
    `/organizations/${organizationId}/projects`
  );
  return response.data;
};

export const createProject = async (
  organizationId: number,
  project: ProjectRequest
): Promise<Project> => {
  const response = await api.post(
    `/organizations/${organizationId}/projects`,
    project
  );
  return response.data;
};

export const updateProject = async (
  organizationId: number,
  projectId: number,
  project: ProjectRequest
): Promise<Project> => {
  const response = await api.put(
    `/organizations/${organizationId}/projects/${projectId}`,
    project
  );
  return response.data;
};

export const deleteProject = async (
  organizationId: number,
  projectId: number
): Promise<void> => {
  await api.delete(
    `/organizations/${organizationId}/projects/${projectId}`
  );
};
