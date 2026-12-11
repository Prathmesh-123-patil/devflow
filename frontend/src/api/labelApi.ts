
import api from "./axios";
import type { Label } from "./taskApi";

// LABEL REQUEST
export interface LabelRequest {
  name: string;
  color: string;
}

const labelUrl = (
  organizationId: number,
  projectId: number
) =>
  `/organizations/${organizationId}/projects/${projectId}/labels`;

// GET PROJECT LABELS
export const getLabels = async (
  organizationId: number,
  projectId: number
): Promise<Label[]> => {
  const response = await api.get(
    labelUrl(organizationId, projectId)
  );

  return response.data;
};

// CREATE LABEL
export const createLabel = async (
  organizationId: number,
  projectId: number,
  label: LabelRequest
): Promise<Label> => {
  const response = await api.post(
    labelUrl(organizationId, projectId),
    label
  );

  return response.data;
};

// UPDATE LABEL
export const updateLabel = async (
  organizationId: number,
  projectId: number,
  labelId: number,
  label: LabelRequest
): Promise<Label> => {
  const response = await api.put(
    `${labelUrl(organizationId, projectId)}/${labelId}`,
    label
  );

  return response.data;
};

// DELETE LABEL
export const deleteLabel = async (
  organizationId: number,
  projectId: number,
  labelId: number
): Promise<void> => {
  await api.delete(
    `${labelUrl(organizationId, projectId)}/${labelId}`
  );
};
