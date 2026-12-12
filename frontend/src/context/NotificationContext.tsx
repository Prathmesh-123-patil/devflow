
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
  type ReactNode,
} from "react";

import {
  getNotifications,
  getUnreadCount,
  markNotificationAsRead,
  markNotificationAsUnread,
  markAllNotificationsAsRead,
  deleteNotification,
  type Notification,
} from "../api/notificationApi";

import { connectNotificationSocket } from "../services/notificationSocket";
import type { Client } from "@stomp/stompjs";

type NotificationContextType = {
  notifications: Notification[];
  unreadCount: number;
  loading: boolean;
  refreshNotifications: () => Promise<void>;
  markAsRead: (id: number) => Promise<void>;
  markAsUnread: (id: number) => Promise<void>;
  markAllAsRead: () => Promise<void>;
  removeNotification: (id: number) => Promise<void>;
};

const NotificationContext =
  createContext<NotificationContextType | undefined>(undefined);

export const NotificationProvider = ({
  children,
}: {
  children: ReactNode;
}) => {
  const [notifications, setNotifications] = useState<Notification[]>([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [loading, setLoading] = useState(false);

  const [token, setToken] = useState<string | null>(() =>
    localStorage.getItem("accessToken")
  );

  // Detect login and logout events.
  useEffect(() => {
    const handleAuthChange = () => {
      setToken(localStorage.getItem("accessToken"));
    };

    window.addEventListener("devflow-auth-changed", handleAuthChange);
    window.addEventListener("storage", handleAuthChange);

    return () => {
      window.removeEventListener("devflow-auth-changed", handleAuthChange);
      window.removeEventListener("storage", handleAuthChange);
    };
  }, []);

  const refreshNotifications = useCallback(async () => {
    const [notificationData, count] = await Promise.all([
      getNotifications(),
      getUnreadCount(),
    ]);

    setNotifications(notificationData);
    setUnreadCount(count);
  }, []);

  // Connect only when the user is logged in.
  useEffect(() => {
    if (!token) {
      setNotifications([]);
      setUnreadCount(0);
      setLoading(false);
      return;
    }

    let active = true;
    let socketClient: Client | null = null;

    const loadNotifications = async () => {
      setLoading(true);

      try {
        const [notificationData, count] = await Promise.all([
          getNotifications(),
          getUnreadCount(),
        ]);

        if (active) {
          setNotifications((previous) => {
            const existingIds = new Set(
              previous.map((item) => item.id)
            );

            const newNotifications = notificationData.filter(
              (item) => !existingIds.has(item.id)
            );

            return [...newNotifications, ...previous];
          });

          setUnreadCount(count);
        }
      } catch (error) {
        console.error("Failed to load notifications:", error);
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    socketClient = connectNotificationSocket((notification) => {
      if (!active) return;

      setNotifications((previous) => {
        if (previous.some((item) => item.id === notification.id)) {
          return previous;
        }

        return [notification, ...previous];
      });

      if (!notification.isRead) {
        setUnreadCount((previous) => previous + 1);
      }
    });

    void loadNotifications();

    return () => {
      active = false;

      if (socketClient) {
        void socketClient.deactivate();
      }
    };
  }, [token]);

  const markAsRead = async (id: number) => {
    const existing = notifications.find((item) => item.id === id);

    if (!existing || existing.isRead) return;

    const updated = await markNotificationAsRead(id);

    setNotifications((previous) =>
      previous.map((item) => (item.id === id ? updated : item))
    );

    setUnreadCount((previous) => Math.max(0, previous - 1));
  };

  const markAsUnread = async (id: number) => {
    const existing = notifications.find((item) => item.id === id);

    if (!existing || !existing.isRead) return;

    const updated = await markNotificationAsUnread(id);

    setNotifications((previous) =>
      previous.map((item) => (item.id === id ? updated : item))
    );

    setUnreadCount((previous) => previous + 1);
  };

  const markAllAsRead = async () => {
    await markAllNotificationsAsRead();

    setNotifications((previous) =>
      previous.map((item) => ({ ...item, isRead: true }))
    );

    setUnreadCount(0);
  };

  const removeNotification = async (id: number) => {
    const notification = notifications.find((item) => item.id === id);

    await deleteNotification(id);

    setNotifications((previous) =>
      previous.filter((item) => item.id !== id)
    );

    if (notification && !notification.isRead) {
      setUnreadCount((previous) => Math.max(0, previous - 1));
    }
  };

  return (
    <NotificationContext.Provider
      value={{
        notifications,
        unreadCount,
        loading,
        refreshNotifications,
        markAsRead,
        markAsUnread,
        markAllAsRead,
        removeNotification,
      }}
    >
      {children}
    </NotificationContext.Provider>
  );
};

export const useNotifications = () => {
  const context = useContext(NotificationContext);

  if (!context) {
    throw new Error(
      "useNotifications must be used inside NotificationProvider"
    );
  }

  return context;
};
