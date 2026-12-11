
import api from "./axios";

export interface TaskAttachment {
  id: number;
  fileName: string;
  contentType: string;
  fileSize: number;
  uploadedAt: string;
}

const attachmentUrl = (
  organizationId: number,
  projectId: number,
  taskId: number
) =>
  `/organizations/${organizationId}/projects/${projectId}/tasks/${taskId}/attachments`;

export const getTaskAttachments = async (
  organizationId: number,
  projectId: number,
  taskId: number
): Promise<TaskAttachment[]> => {
  const response = await api.get(
    attachmentUrl(organizationId, projectId, taskId)
  );

  return response.data;
};

export const uploadTaskAttachment = async (
  organizationId: number,
  projectId: number,
  taskId: number,
  file: File
): Promise<TaskAttachment> => {
  const formData = new FormData();
  formData.append("file", file);

  const response = await api.post(
    attachmentUrl(organizationId, projectId, taskId),
    formData
  );

  return response.data;
};

export const downloadTaskAttachment = async (
  organizationId: number,
  projectId: number,
  taskId: number,
  attachmentId: number
): Promise<Blob> => {
  const response = await api.get(
    `${attachmentUrl(organizationId, projectId, taskId)}/${attachmentId}/download`,
    {
      responseType: "blob",
    }
  );

  return response.data;
};

export const deleteTaskAttachment = async (
  organizationId: number,
  projectId: number,
  taskId: number,
  attachmentId: number
): Promise<void> => {
  await api.delete(
    `${attachmentUrl(organizationId, projectId, taskId)}/${attachmentId}`
  );
};
