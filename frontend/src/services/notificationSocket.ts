import { Client } from "@stomp/stompjs";
import type { IMessage } from "@stomp/stompjs";
import type { Notification } from "../api/notificationApi";

const getWebSocketUrl = (): string => {
  const apiBaseUrl =
    import.meta.env.VITE_API_BASE_URL || "http://localhost:8081";

  const baseUrl = apiBaseUrl.replace(/\/api\/?$/, "").replace(/\/$/, "");

  if (baseUrl.startsWith("https://")) {
    return baseUrl.replace("https://", "wss://") + "/ws";
  }

  if (baseUrl.startsWith("http://")) {
    return baseUrl.replace("http://", "ws://") + "/ws";
  }

  return baseUrl + "/ws";
};

export const connectNotificationSocket = (
  onNotification: (notification: Notification) => void
): Client | null => {
  const token = localStorage.getItem("accessToken");

  if (!token) {
    console.warn("WebSocket connection skipped: access token not found.");
    return null;
  }

  const client = new Client({
    brokerURL: getWebSocketUrl(),
    connectHeaders: {
      Authorization: `Bearer ${token}`,
    },
    reconnectDelay: 5000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,

    onConnect: () => {
      console.log("DevFlow notification WebSocket connected.");

      client.subscribe("/user/queue/notifications", (message: IMessage) => {
        try {
          const notification = JSON.parse(message.body) as Notification;
          onNotification(notification);
        } catch (error) {
          console.error("Failed to parse notification:", error);
        }
      });
    },

    onStompError: (frame) => {
      console.error("STOMP error:", frame.headers["message"]);
    },

    onWebSocketError: (error) => {
      console.error("WebSocket error:", error);
    },
  });

  client.activate();

  return client;
};

