import { Client } from "@stomp/stompjs";
import type { IMessage } from "@stomp/stompjs";

export interface AppNotification {
  title: string;
  message: string;
  type: string;
  timestamp: string;
}

const WEBSOCKET_URL = "ws://localhost:8081/ws";

export const connectNotificationSocket = (
  onNotification: (notification: AppNotification) => void,
  onError?: (error: unknown) => void
): Client => {
  const token = localStorage.getItem("brewops_token");

  if (!token) {
    throw new Error("Authentication token not found. Please log in.");
  }

  const client = new Client({
    brokerURL: WEBSOCKET_URL,

    connectHeaders: {
      Authorization: `Bearer ${token}`,
    },

    reconnectDelay: 5000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,

    onConnect: () => {
      console.log("BrewOps WebSocket connected");

      client.subscribe(
        "/user/queue/notifications",
        (message: IMessage) => {
          try {
            const notification: AppNotification =
              JSON.parse(message.body);

            onNotification(notification);
          } catch (error) {
            console.error("Invalid notification payload:", error);
          }
        }
      );
    },

    onStompError: (frame) => {
      console.error("WebSocket STOMP error:", frame.headers["message"]);
      onError?.(frame);
    },

    onWebSocketError: (event) => {
      console.error("WebSocket connection error:", event);
      onError?.(event);
    },

    onDisconnect: () => {
      console.log("BrewOps WebSocket disconnected");
    },
  });

  client.activate();

  return client;
};

export const disconnectNotificationSocket = async (
  client: Client | null
): Promise<void> => {
  if (client && client.active) {
    await client.deactivate();
  }
};
