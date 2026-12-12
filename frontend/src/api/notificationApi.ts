import api from "./axios";

export type Notification = {
  id: number;
  message: string;
  type: string;
  isRead: boolean;
  createdAt: string;
};

export const getNotifications = async (): Promise<Notification[]> => {
  const response = await api.get<Notification[]>("/notifications");
  return response.data;
};

export const getUnreadCount = async (): Promise<number> => {
  const response = await api.get<number>("/notifications/unread/count");
  return response.data;
};

export const markNotificationAsRead = async (
  id: number
): Promise<Notification> => {
  const response = await api.patch<Notification>(`/notifications/${id}/read`);
  return response.data;
};

export const markNotificationAsUnread = async (
  id: number
): Promise<Notification> => {
  const response = await api.patch<Notification>(
    `/notifications/${id}/unread`
  );
  return response.data;
};

export const markAllNotificationsAsRead = async (): Promise<void> => {
  await api.patch("/notifications/read-all");
};

export const deleteNotification = async (id: number): Promise<void> => {
  await api.delete(`/notifications/${id}`);
};
