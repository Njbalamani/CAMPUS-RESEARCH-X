import { useCallback, useEffect, useId, useState } from "react";
import type { AuditLog, PageData, TableColumn } from "../types";
import { StatusBadge } from "../components/Badge";
import { DataTable } from "../components/DataTable";
import { ExportButton } from "../components/ExportButton";
import { Icon } from "../components/Icon";
import { PageHeader } from "../components/PageHeader";
import { useAuth } from "../context/AuthContext";
import { getErrorMessage } from "../services/api";
import { listResource } from "../services/resources";
import { formatDateTime } from "../utils/format";

const emptyPage: PageData<AuditLog> = {
  content: [],
  page: 0,
  size: 10,
  totalElements: 0,
  totalPages: 0
};

const columns: TableColumn<AuditLog>[] = [
  {
    key: "timestamp",
    header: "Timestamp",
    render: (row) => formatDateTime(row.timestamp ?? row.createdAt)
  },
  {
    key: "actor",
    header: "Actor",
    render: (row) => String(row.actor ?? row.userName ?? row.userEmail ?? "System")
  },
  {
    key: "action",
    header: "Action",
    render: (row) => <strong>{String(row.action ?? "—")}</strong>
  },
  {
    key: "entity",
    header: "Entity",
    render: (row) => (
      <div className="cell-stack">
        <span>{String(row.entityType ?? "—")}</span>
        <span>{row.entityId !== undefined ? `ID ${row.entityId}` : ""}</span>
      </div>
    )
  },
  {
    key: "details",
    header: "Details",
    render: (row) => (
      <span className="cell-clamp" title={String(row.details ?? row.description ?? "")}>
        {String(row.details ?? row.description ?? "—")}
      </span>
    )
  },
  {
    key: "ipAddress",
    header: "IP address",
    render: (row) => String(row.ipAddress ?? "—")
  },
  {
    key: "status",
    header: "Result",
    render: (row) => <StatusBadge status={row.status ?? "SUCCESS"} />
  }
];

export default function AuditLogsPage() {
  const { hasAnyRole } = useAuth();
  const searchId = useId();
  const [data, setData] = useState<PageData<AuditLog>>(emptyPage);
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [searchInput, setSearchInput] = useState("");
  const [search, setSearch] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [refreshToken, setRefreshToken] = useState(0);

  const allowed = hasAnyRole(["SUPER_ADMIN", "RESEARCH_DIRECTOR"]);
  const refresh = useCallback(() => setRefreshToken((current) => current + 1), []);

  useEffect(() => {
    if (!allowed) {
      setLoading(false);
      return;
    }
    let active = true;
    setLoading(true);
    setError(null);
    listResource<AuditLog>("/audit/logs", { page, size, search })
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
  }, [allowed, page, size, search, refreshToken]);

  if (!allowed) {
    return (
      <div className="page">
        <PageHeader
          eyebrow="Administration"
          title="Audit logs"
          description="Institutional activity history is restricted to super administrators and research directors."
        />
        <section className="card empty-panel">
          <span className="empty-icon">
            <Icon name="shield" size={26} />
          </span>
          <h2>Access restricted</h2>
          <p>Your account does not have permission to view audit logs.</p>
        </section>
      </div>
    );
  }

  return (
    <div className="page">
      <PageHeader
        eyebrow="Administration"
        title="Audit logs"
        description="Review an immutable trail of user and system activity across the platform."
        actions={
          <>
            <ExportButton path="/audit/logs/export" filename="audit-logs.csv" label="Export CSV" />
            <button type="button" className="button button-secondary" onClick={refresh} disabled={loading}>
              <Icon name="refresh" size={16} />
              Refresh
            </button>
          </>
        }
      />
      <section className="card table-card">
        <div className="table-toolbar">
          <form
            className="toolbar-search"
            role="search"
            onSubmit={(event) => {
              event.preventDefault();
              setPage(0);
              setSearch(searchInput.trim());
            }}
          >
            <label className="sr-only" htmlFor={searchId}>
              Search audit logs
            </label>
            <div className="search-control">
              <Icon name="search" size={16} />
              <input
                id={searchId}
                type="search"
                value={searchInput}
                onChange={(event) => setSearchInput(event.target.value)}
                placeholder="Search by actor, action, or entity"
              />
            </div>
            <button type="submit" className="button button-secondary button-small">
              Search
            </button>
          </form>
          <div className="toolbar-filters">
            <div className="filter-control">
              <label className="sr-only" htmlFor="audit-size">
                Rows per page
              </label>
              <select
                id="audit-size"
                value={size}
                onChange={(event) => {
                  setSize(Number(event.target.value));
                  setPage(0);
                }}
              >
                <option value={10}>10 rows</option>
                <option value={25}>25 rows</option>
                <option value={50}>50 rows</option>
              </select>
            </div>
          </div>
        </div>
        <DataTable<AuditLog>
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
          tableLabel="Audit logs"
          emptyMessage="No audit activity found."
        />
      </section>
    </div>
  );
}
