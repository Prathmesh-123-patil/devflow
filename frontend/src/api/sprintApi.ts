
import api from "./axios";

export type SprintStatus =
  | "PLANNED"
  | "ACTIVE"
  | "COMPLETED"
  | "CANCELLED";

export type TaskStatus =
  | "TODO"
  | "IN_PROGRESS"
  | "IN_REVIEW"
  | "DONE"
  | "BLOCKED";

export type TaskPriority =
  | "LOW"
  | "MEDIUM"
  | "HIGH"
  | "URGENT";

export interface SprintRequest {
  name: string;
  goal?: string;
  startDate: string;
  endDate: string;
}

export interface SprintResponse {
  id: number;
  name: string;
  goal: string | null;
  status: SprintStatus;
  startDate: string;
  endDate: string;
  projectId: number;
  createdAt: string;
}

export interface SprintTaskResponse {
  id: number;
  title: string;
  description: string;
  status: TaskStatus;
  priority: TaskPriority;
  dueDate: string | null;
  projectId: number;
  assignedTo: number | null;
  assignedToName: string | null;
  createdBy: number;
  createdAt: string;
  labels: unknown[];
}

export interface SprintProgressResponse {
  sprintId: number;
  totalTasks: number;
  completedTasks: number;
  inProgressTasks: number;
  todoTasks: number;
  completionPercentage: number;
}

// BURNDOWN CHART TYPES
export interface BurndownPoint {
  date: string;
  remainingTasks: number;
  idealRemainingTasks: number;
}

export interface SprintBurndownResponse {
  sprintId: number;
  sprintName: string;
  startDate: string;
  endDate: string;
  initialTasks: number;
  dailyData: BurndownPoint[];
}

const sprintUrl = (
  organizationId: number,
  projectId: number
) =>
  `/organizations/${organizationId}/projects/${projectId}/sprints`;

// GET ALL SPRINTS
export const getSprints = async (
  organizationId: number,
  projectId: number
): Promise<SprintResponse[]> => {
  const response = await api.get(
    sprintUrl(organizationId, projectId)
  );

  return response.data;
};

// CREATE SPRINT
export const createSprint = async (
  organizationId: number,
  projectId: number,
  request: SprintRequest
): Promise<SprintResponse> => {
  const response = await api.post(
    sprintUrl(organizationId, projectId),
    request
  );

  return response.data;
};

// UPDATE SPRINT
export const updateSprint = async (
  organizationId: number,
  projectId: number,
  sprintId: number,
  request: SprintRequest
): Promise<SprintResponse> => {
  const response = await api.put(
    `${sprintUrl(organizationId, projectId)}/${sprintId}`,
    request
  );

  return response.data;
};

// START SPRINT
export const startSprint = async (
  organizationId: number,
  projectId: number,
  sprintId: number
): Promise<SprintResponse> => {
  const response = await api.patch(
    `${sprintUrl(organizationId, projectId)}/${sprintId}/start`
  );

  return response.data;
};

// COMPLETE SPRINT
export const completeSprint = async (
  organizationId: number,
  projectId: number,
  sprintId: number
): Promise<SprintResponse> => {
  const response = await api.patch(
    `${sprintUrl(organizationId, projectId)}/${sprintId}/complete`
  );

  return response.data;
};

// CANCEL SPRINT
export const cancelSprint = async (
  organizationId: number,
  projectId: number,
  sprintId: number
): Promise<SprintResponse> => {
  const response = await api.patch(
    `${sprintUrl(organizationId, projectId)}/${sprintId}/cancel`
  );

  return response.data;
};

// ASSIGN TASK TO SPRINT
export const assignTaskToSprint = async (
  organizationId: number,
  projectId: number,
  sprintId: number,
  taskId: number
): Promise<SprintTaskResponse> => {
  const response = await api.post(
    `${sprintUrl(organizationId, projectId)}/${sprintId}/tasks/${taskId}`
  );

  return response.data;
};

// REMOVE TASK FROM SPRINT
export const removeTaskFromSprint = async (
  organizationId: number,
  projectId: number,
  sprintId: number,
  taskId: number
): Promise<void> => {
  await api.delete(
    `${sprintUrl(organizationId, projectId)}/${sprintId}/tasks/${taskId}`
  );
};

// GET ALL TASKS IN A SPRINT
export const getSprintTasks = async (
  organizationId: number,
  projectId: number,
  sprintId: number
): Promise<SprintTaskResponse[]> => {
  const response = await api.get(
    `${sprintUrl(organizationId, projectId)}/${sprintId}/tasks`
  );

  return response.data;
};

// GET SPRINT PROGRESS
export const getSprintProgress = async (
  organizationId: number,
  projectId: number,
  sprintId: number
): Promise<SprintProgressResponse> => {
  const response = await api.get(
    `${sprintUrl(organizationId, projectId)}/${sprintId}/progress`
  );

  return response.data;
};

// GET SPRINT BURNDOWN DATA
export const getSprintBurndown = async (
  organizationId: number,
  projectId: number,
  sprintId: number
): Promise<SprintBurndownResponse> => {
  const response = await api.get(
    `${sprintUrl(organizationId, projectId)}/${sprintId}/report/burndown`
  );

  return response.data;
};
