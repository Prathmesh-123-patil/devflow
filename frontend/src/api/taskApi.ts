
import api from "./axios";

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

// LABEL
export interface Label {
  id: number;
  name: string;
  color: string;
  projectId: number;
  createdAt: string;
}

// TASK
export interface Task {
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
  labels: Label[];
}

// TASK REQUEST
export interface TaskRequest {
  title: string;
  description: string;
  status: TaskStatus;
  priority: TaskPriority;
  dueDate: string | null;
  assignedTo: number | null;
  labelIds?: number[];
}

// TASK COMMENT
export interface TaskComment {
  id: number;
  content: string;
  taskId: number;
  userId: number;
  userName: string;
  createdAt: string;
  updatedAt: string;
}

// COMMENT REQUEST
export interface CommentRequest {
  content: string;
}

// ORGANIZATION MEMBER
export interface OrganizationMember {
  id: number;
  userId: number;
  fullName: string;
  email: string;
  role: string;
  joinedAt: string;
}

// TASK DEPENDENCY RESPONSE
export interface TaskDependency {
  dependencyId: number;
  taskId: number;
  taskTitle: string;
  dependsOnTaskId: number;
  dependsOnTaskTitle: string;
  dependsOnTaskStatus: string;
  createdAt: string;
}

// SEARCH AND FILTER PARAMETERS
export interface TaskSearchParams {
  search?: string;
  status?: TaskStatus;
  priority?: TaskPriority;
  assigneeId?: number;
  unassigned?: boolean;
  labelId?: number;
  page?: number;
  size?: number;
  sortBy?: string;
  direction?: "asc" | "desc";
}

const taskUrl = (
  organizationId: number,
  projectId: number
) =>
  `/organizations/${organizationId}/projects/${projectId}/tasks`;

const commentUrl = (
  organizationId: number,
  projectId: number,
  taskId: number
) =>
  `${taskUrl(organizationId, projectId)}/${taskId}/comments`;

const dependencyUrl = (
  organizationId: number,
  projectId: number,
  taskId: number
) =>
  `${taskUrl(organizationId, projectId)}/${taskId}/dependencies`;

// GET TASKS
export const getTasks = async (
  organizationId: number,
  projectId: number
): Promise<Task[]> => {
  const response = await api.get(taskUrl(organizationId, projectId));
  return response.data;
};

// CREATE TASK
export const createTask = async (
  organizationId: number,
  projectId: number,
  task: TaskRequest
): Promise<Task> => {
  const response = await api.post(
    taskUrl(organizationId, projectId),
    task
  );
  return response.data;
};

// UPDATE TASK
export const updateTask = async (
  organizationId: number,
  projectId: number,
  taskId: number,
  task: TaskRequest
): Promise<Task> => {
  const response = await api.put(
    `${taskUrl(organizationId, projectId)}/${taskId}`,
    task
  );
  return response.data;
};

// DELETE TASK
export const deleteTask = async (
  organizationId: number,
  projectId: number,
  taskId: number
): Promise<void> => {
  await api.delete(`${taskUrl(organizationId, projectId)}/${taskId}`);
};

// GET ORGANIZATION MEMBERS
export const getOrganizationMembers = async (
  organizationId: number
): Promise<OrganizationMember[]> => {
  const response = await api.get(
    `/organizations/${organizationId}/members`
  );
  return response.data;
};

// SEARCH AND FILTER TASKS
export const searchTasks = async (
  organizationId: number,
  projectId: number,
  params: TaskSearchParams
): Promise<any> => {
  const response = await api.get(
    `${taskUrl(organizationId, projectId)}/search`,
    { params }
  );
  return response.data;
};

// GET TASK COMMENTS
export const getTaskComments = async (
  organizationId: number,
  projectId: number,
  taskId: number
): Promise<TaskComment[]> => {
  const response = await api.get(
    commentUrl(organizationId, projectId, taskId)
  );
  return response.data;
};

// ADD TASK COMMENT
export const addTaskComment = async (
  organizationId: number,
  projectId: number,
  taskId: number,
  request: CommentRequest
): Promise<TaskComment> => {
  const response = await api.post(
    commentUrl(organizationId, projectId, taskId),
    request
  );
  return response.data;
};

// UPDATE TASK COMMENT
export const updateTaskComment = async (
  organizationId: number,
  projectId: number,
  taskId: number,
  commentId: number,
  request: CommentRequest
): Promise<TaskComment> => {
  const response = await api.put(
    `${commentUrl(organizationId, projectId, taskId)}/${commentId}`,
    request
  );
  return response.data;
};

// DELETE TASK COMMENT
export const deleteTaskComment = async (
  organizationId: number,
  projectId: number,
  taskId: number,
  commentId: number
): Promise<void> => {
  await api.delete(
    `${commentUrl(organizationId, projectId, taskId)}/${commentId}`
  );
};

// ADD TASK DEPENDENCY
export const addTaskDependency = async (
  organizationId: number,
  projectId: number,
  taskId: number,
  dependsOnTaskId: number
): Promise<TaskDependency> => {
  const response = await api.post(
    `${dependencyUrl(organizationId, projectId, taskId)}/${dependsOnTaskId}`
  );
  return response.data;
};

// GET TASK DEPENDENCIES (PREREQUISITES)
export const getTaskDependencies = async (
  organizationId: number,
  projectId: number,
  taskId: number
): Promise<TaskDependency[]> => {
  const response = await api.get(
    dependencyUrl(organizationId, projectId, taskId)
  );
  return response.data;
};

// GET TASK DEPENDENTS
export const getTaskDependents = async (
  organizationId: number,
  projectId: number,
  taskId: number
): Promise<TaskDependency[]> => {
  const response = await api.get(
    `${dependencyUrl(organizationId, projectId, taskId)}/dependents`
  );
  return response.data;
};

// REMOVE TASK DEPENDENCY
export const removeTaskDependency = async (
  organizationId: number,
  projectId: number,
  taskId: number,
  dependsOnTaskId: number
): Promise<void> => {
  await api.delete(
    `${dependencyUrl(organizationId, projectId, taskId)}/${dependsOnTaskId}`
  );
};
