import { useState } from "react";
import { useNotifications } from "../context/NotificationContext";

function NotificationBell() {
  const {
    notifications,
    unreadCount,
    loading,
    refreshNotifications,
    markAsRead,
    markAsUnread,
    markAllAsRead,
    removeNotification,
  } = useNotifications();

  const [isOpen, setIsOpen] = useState(false);
  const [actionError, setActionError] = useState("");

  const handleOpen = async () => {
    const nextState = !isOpen;
    setIsOpen(nextState);
    setActionError("");

    if (nextState) {
      try {
        await refreshNotifications();
      } catch {
        setActionError("Unable to refresh notifications.");
      }
    }
  };

  const handleAction = async (action: () => Promise<void>) => {
    try {
      setActionError("");
      await action();
    } catch {
      setActionError("Unable to complete this notification action.");
    }
  };

  return (
    <div className="relative">
      <button
        type="button"
        onClick={handleOpen}
        aria-label="Notifications"
        aria-expanded={isOpen}
        className="relative rounded-lg border border-gray-200 bg-white px-4 py-2 text-xl shadow-sm hover:bg-gray-50"
      >
        🔔

        {unreadCount > 0 && (
          <span className="absolute -right-2 -top-2 flex h-5 min-w-5 items-center justify-center rounded-full bg-red-600 px-1 text-xs font-bold text-white">
            {unreadCount > 99 ? "99+" : unreadCount}
          </span>
        )}
      </button>

      {isOpen && (
        <div className="absolute right-0 z-50 mt-3 w-80 max-w-[90vw] rounded-xl border border-gray-200 bg-white shadow-xl sm:w-96">
          <div className="flex items-center justify-between border-b p-4">
            <div>
              <h3 className="font-bold text-gray-800">Notifications</h3>
              <p className="text-xs text-gray-500">
                {unreadCount} unread
              </p>
            </div>

            <button
              type="button"
              onClick={() =>
                handleAction(markAllAsRead)
              }
              disabled={unreadCount === 0}
              className="text-xs font-medium text-blue-600 hover:text-blue-800 disabled:opacity-40"
            >
              Mark all as read
            </button>
          </div>

          {actionError && (
            <p className="border-b bg-red-50 p-3 text-xs text-red-600">
              {actionError}
            </p>
          )}

          <div className="max-h-96 overflow-y-auto">
            {loading ? (
              <p className="p-6 text-center text-sm text-gray-500">
                Loading notifications...
              </p>
            ) : notifications.length === 0 ? (
              <p className="p-6 text-center text-sm text-gray-500">
                No notifications yet.
              </p>
            ) : (
              notifications.map((notification) => (
                <div
                  key={notification.id}
                  className={`border-b p-4 ${
                    notification.isRead ? "bg-white" : "bg-blue-50"
                  }`}
                >
                  <div className="flex items-start justify-between gap-3">
                    <div className="min-w-0">
                      <p className="break-words text-sm text-gray-800">
                        {notification.message}
                      </p>

                      <p className="mt-2 text-xs text-gray-500">
                        {new Date(notification.createdAt).toLocaleString()}
                      </p>

                      <span className="mt-1 inline-block text-xs text-gray-400">
                        {notification.type}
                      </span>
                    </div>

                    {!notification.isRead && (
                      <span className="mt-1 h-2 w-2 shrink-0 rounded-full bg-blue-600" />
                    )}
                  </div>

                  <div className="mt-3 flex flex-wrap gap-3 text-xs">
                    {notification.isRead ? (
                      <button
                        type="button"
                        onClick={() =>
                          handleAction(() =>
                            markAsUnread(notification.id)
                          )
                        }
                        className="font-medium text-blue-600 hover:underline"
                      >
                        Mark unread
                      </button>
                    ) : (
                      <button
                        type="button"
                        onClick={() =>
                          handleAction(() =>
                            markAsRead(notification.id)
                          )
                        }
                        className="font-medium text-blue-600 hover:underline"
                      >
                        Mark as read
                      </button>
                    )}

                    <button
                      type="button"
                      onClick={() =>
                        handleAction(() =>
                          removeNotification(notification.id)
                        )
                      }
                      className="font-medium text-red-600 hover:underline"
                    >
                      Delete
                    </button>
                  </div>
                </div>
              ))
            )}
          </div>

          <div className="border-t p-3 text-right">
            <button
              type="button"
              onClick={() => setIsOpen(false)}
              className="text-sm font-medium text-gray-600 hover:text-gray-900"
            >
              Close
            </button>
          </div>
        </div>
      )}
    </div>
  );
}

export default NotificationBell;
