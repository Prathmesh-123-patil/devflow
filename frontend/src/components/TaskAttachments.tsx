
import { useEffect, useRef, useState } from "react";
import {
  getTaskAttachments,
  uploadTaskAttachment,
  downloadTaskAttachment,
  deleteTaskAttachment,
  type TaskAttachment,
} from "../api/taskAttachmentApi";

interface TaskAttachmentsProps {
  organizationId: number;
  projectId: number;
  taskId: number;
}

const MAX_FILE_SIZE = 10 * 1024 * 1024;

const ALLOWED_EXTENSIONS = [
  "pdf",
  "png",
  "jpg",
  "jpeg",
  "txt",
  "doc",
  "docx",
];

const formatFileSize = (bytes: number) => {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
};

const TaskAttachments = ({
  organizationId,
  projectId,
  taskId,
}: TaskAttachmentsProps) => {
  const [attachments, setAttachments] = useState<TaskAttachment[]>([]);
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState("");
  const fileInputRef = useRef<HTMLInputElement>(null);

  const loadAttachments = async () => {
    try {
      setLoading(true);
      setError("");

      const data = await getTaskAttachments(
        organizationId,
        projectId,
        taskId
      );

      setAttachments(data);
    } catch {
      setError("Unable to load attachments.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAttachments();
  }, [organizationId, projectId, taskId]);

  const handleUpload = async (
    event: React.ChangeEvent<HTMLInputElement>
  ) => {
    const file = event.target.files?.[0];

    if (!file) return;

    const extension = file.name.split(".").pop()?.toLowerCase();

    if (!extension || !ALLOWED_EXTENSIONS.includes(extension)) {
      setError("Unsupported file type.");
      event.target.value = "";
      return;
    }

    if (file.size > MAX_FILE_SIZE) {
      setError("File size must not exceed 10 MB.");
      event.target.value = "";
      return;
    }

    try {
      setUploading(true);
      setError("");

      await uploadTaskAttachment(
        organizationId,
        projectId,
        taskId,
        file
      );

      await loadAttachments();
    } catch {
      setError("File upload failed. Please try again.");
    } finally {
      setUploading(false);
      event.target.value = "";
    }
  };

  const handleDownload = async (attachment: TaskAttachment) => {
    try {
      setError("");

      const blob = await downloadTaskAttachment(
        organizationId,
        projectId,
        taskId,
        attachment.id
      );

      const url = window.URL.createObjectURL(blob);
      const link = document.createElement("a");

      link.href = url;
      link.download = attachment.fileName;

      document.body.appendChild(link);
      link.click();
      link.remove();

      window.URL.revokeObjectURL(url);
    } catch {
      setError("Unable to download this attachment.");
    }
  };

  const handleDelete = async (attachmentId: number) => {
    const confirmed = window.confirm(
      "Are you sure you want to delete this attachment?"
    );

    if (!confirmed) return;

    try {
      setError("");

      await deleteTaskAttachment(
        organizationId,
        projectId,
        taskId,
        attachmentId
      );

      setAttachments((current) =>
        current.filter((item) => item.id !== attachmentId)
      );
    } catch {
      setError("Unable to delete this attachment.");
    }
  };

  return (
    <div className="mt-5 rounded-xl border border-gray-200 bg-white p-4">
      <div className="mb-4 flex items-center justify-between">
        <div>
          <h3 className="text-lg font-semibold text-gray-800">
            Attachments
          </h3>
          <p className="text-sm text-gray-500">
            Upload and manage task files
          </p>
        </div>

        <button
          type="button"
          onClick={() => fileInputRef.current?.click()}
          disabled={uploading}
          className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-50"
        >
          {uploading ? "Uploading..." : "+ Upload"}
        </button>

        <input
          ref={fileInputRef}
          type="file"
          accept=".pdf,.png,.jpg,.jpeg,.txt,.doc,.docx"
          className="hidden"
          onChange={handleUpload}
        />
      </div>

      <p className="mb-3 text-xs text-gray-500">
        Allowed: PDF, PNG, JPG, JPEG, TXT, DOC, DOCX. Maximum size: 10 MB.
      </p>

      {error && (
        <div className="mb-3 rounded-lg bg-red-50 p-3 text-sm text-red-600">
          {error}
        </div>
      )}

      {loading ? (
        <p className="py-4 text-center text-sm text-gray-500">
          Loading attachments...
        </p>
      ) : attachments.length === 0 ? (
        <p className="py-5 text-center text-sm text-gray-500">
          No attachments uploaded yet.
        </p>
      ) : (
        <div className="space-y-3">
          {attachments.map((attachment) => (
            <div
              key={attachment.id}
              className="flex items-center justify-between gap-3 rounded-lg border border-gray-100 p-3"
            >
              <div className="min-w-0">
                <p className="truncate text-sm font-medium text-gray-800">
                  {attachment.fileName}
                </p>

                <p className="mt-1 text-xs text-gray-500">
                  {formatFileSize(attachment.fileSize)} ·{" "}
                  {new Date(attachment.uploadedAt).toLocaleDateString()}
                </p>
              </div>

              <div className="flex shrink-0 gap-2">
                <button
                  type="button"
                  onClick={() => handleDownload(attachment)}
                  className="rounded-md bg-gray-100 px-3 py-2 text-xs font-medium text-gray-700 hover:bg-gray-200"
                >
                  Download
                </button>

                <button
                  type="button"
                  onClick={() => handleDelete(attachment.id)}
                  className="rounded-md bg-red-50 px-3 py-2 text-xs font-medium text-red-600 hover:bg-red-100"
                >
                  Delete
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

export default TaskAttachments;
