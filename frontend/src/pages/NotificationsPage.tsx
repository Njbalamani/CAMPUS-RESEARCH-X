import { useCallback, useEffect, useState } from "react";
import type { AppNotification, PageData, TableColumn } from "../types";
import { Badge } from "../components/Badge";
import { DataTable } from "../components/DataTable";
import { Icon } from "../components/Icon";
import { PageHeader } from "../components/PageHeader";
import { useToast } from "../context/ToastContext";
import { api, getErrorMessage } from "../services/api";
import { listResource } from "../services/resources";
import { formatDateTime } from "../utils/format";

const emptyPage: PageData<AppNotification> = {
  content: [],
  page: 0,
  size: 10,
  totalElements: 0,
  totalPages: 0
};

function isUnread(notification: AppNotification): boolean {
  return !(notification.read ?? notification.isRead ?? false);
}

export default function NotificationsPage() {
  const toast = useToast();
  const [data, setData] = useState<PageData<AppNotification>>(emptyPage);
  const [page, setPage] = useState(0);
  const [size] = useState(10);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [refreshToken, setRefreshToken] = useState(0);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [markingAll, setMarkingAll] = useState(false);

  const refresh = useCallback(() => setRefreshToken((current) => current + 1), []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    listResource<AppNotification>("/notifications", { page, size })
      .then((result) => {
        if (active) {
          setData(result);
        }
      })
      .catch((requestError: unknown) => {
        if (active) {
          setError(getErrorMessage(requestError));
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });
    return () => {
      active = false;
    };
  }, [page, size, refreshToken]);

  const markRead = async (notification: AppNotification) => {
    if (!notification.id) {
      return;
    }
    setBusyId(String(notification.id));
    try {
      await api.post(`/notifications/${notification.id}/read`);
      toast.success("Notification marked as read.");
      refresh();
    } catch (requestError: unknown) {
      toast.error(getErrorMessage(requestError));
    } finally {
      setBusyId(null);
    }
  };

  const markAllRead = async () => {
    setMarkingAll(true);
    try {
      await api.post("/notifications/read-all");
      toast.success("All notifications marked as read.");
      refresh();
    } catch (requestError: unknown) {
      toast.error(getErrorMessage(requestError));
    } finally {
      setMarkingAll(false);
    }
  };

  const columns: TableColumn<AppNotification>[] = [
    {
      key: "notification",
      header: "Notification",
      render: (row) => (
        <div className={`notification-cell ${isUnread(row) ? "is-unread" : ""}`}>
          <span className="notification-dot" aria-hidden="true" />
          <div className="cell-stack">
            <strong>{String(row.title ?? "Notification")}</strong>
            <span>{String(row.message ?? "")}</span>
          </div>
        </div>
      )
    },
    {
      key: "type",
      header: "Type",
      render: (row) => <Badge tone="info">{String(row.type ?? "General")}</Badge>
    },
    {
      key: "createdAt",
      header: "Received",
      render: (row) => formatDateTime(row.createdAt ?? row.createdDate)
    },
    {
      key: "read",
      header: "Status",
      render: (row) =>
        isUnread(row) ? <Badge tone="warning">Unread</Badge> : <Badge tone="neutral">Read</Badge>
    }
  ];

  return (
    <div className="page">
      <PageHeader
        eyebrow="Administration"
        title="Notifications"
        description="Review workflow updates, approval requests, and system alerts."
        actions={
          <>
            <button type="button" className="button button-secondary" onClick={refresh} disabled={loading}>
              <Icon name="refresh" size={16} />
              Refresh
            </button>
            <button
              type="button"
              className="button button-primary"
              onClick={() => void markAllRead()}
              disabled={markingAll || data.content.length === 0}
            >
              {markingAll ? <span className="button-spinner" aria-hidden="true" /> : <Icon name="check" size={16} />}
              {markingAll ? "Marking" : "Mark all read"}
            </button>
          </>
        }
      />
      <section className="card table-card">
        <DataTable<AppNotification>
          columns={columns}
          rows={data.content}
          loading={loading}
          error={error}
          onRetry={refresh}
          page={page}
          size={size}
          totalPages={data.totalPages}
          totalElements={data.totalElements}
          onPageChange={setPage}
          tableLabel="Notifications"
          emptyMessage="You have no notifications."
          actions={(row) =>
            isUnread(row) ? (
              <button
                type="button"
                className="button button-ghost button-small"
                onClick={() => void markRead(row)}
                disabled={busyId === String(row.id)}
              >
                {busyId === String(row.id) ? (
                  <span className="button-spinner" aria-hidden="true" />
                ) : (
                  <Icon name="check" size={14} />
                )}
                Mark read
              </button>
            ) : null
          }
        />
      </section>
    </div>
  );
}
