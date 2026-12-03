import { useCallback, useEffect, useState } from "react";
import type { FilterConfig, FormFieldConfig, Patent, TableColumn } from "../types";
import { ResourcePage } from "../components/ResourcePage";
import { StatusBadge } from "../components/Badge";
import { Icon } from "../components/Icon";
import { InlineError } from "../components/States";
import { api, getErrorMessage } from "../services/api";
import { toList } from "../utils/data";
import { formatDate } from "../utils/format";

const statuses = [
  { label: "Filed", value: "FILED" },
  { label: "Pending", value: "PENDING" },
  { label: "Granted", value: "GRANTED" },
  { label: "Expired", value: "EXPIRED" },
  { label: "Abandoned", value: "ABANDONED" }
];

const columns: TableColumn<Patent>[] = [
  {
    key: "title",
    header: "Patent",
    render: (row) => (
      <div className="cell-stack">
        <strong>{String(row.title ?? "Untitled patent")}</strong>
        <span>{String(row.patentNumber ?? "Number pending")}</span>
      </div>
    )
  },
  {
    key: "inventors",
    header: "Inventors",
    render: (row) => (
      <span className="cell-clamp" title={String(row.inventors ?? "")}>
        {String(row.inventors ?? "—")}
      </span>
    )
  },
  {
    key: "filingDate",
    header: "Filed",
    render: (row) => formatDate(row.filingDate)
  },
  {
    key: "grantDate",
    header: "Granted",
    render: (row) => formatDate(row.grantDate)
  },
  {
    key: "expiryDate",
    header: "Expires",
    render: (row) => formatDate(row.expiryDate)
  },
  { key: "status", header: "Status", render: (row) => <StatusBadge status={row.status} /> }
];

const fields: FormFieldConfig[] = [
  { name: "title", label: "Patent title", required: true, colSpan: 2, placeholder: "Patent title" },
  { name: "patentNumber", label: "Patent number", placeholder: "US-1234567-B2" },
  { name: "inventors", label: "Inventors", placeholder: "Inventor names, comma separated" },
  { name: "filingDate", label: "Filing date", type: "date" },
  { name: "grantDate", label: "Grant date", type: "date" },
  { name: "expiryDate", label: "Expiry date", type: "date" },
  {
    name: "status",
    label: "Status",
    type: "select",
    required: true,
    defaultValue: "FILED",
    options: statuses
  },
  {
    name: "description",
    label: "Description",
    type: "textarea",
    colSpan: 2,
    placeholder: "Summary of the patented invention"
  }
];

const filters: FilterConfig[] = [
  {
    name: "status",
    label: "All statuses",
    options: statuses
  }
];

function ExpiringPatents() {
  const [daysInput, setDaysInput] = useState(90);
  const [days, setDays] = useState(90);
  const [patents, setPatents] = useState<Patent[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const payload = await api.get<unknown>("/patents/expiring", { days });
      setPatents(toList<Patent>(payload));
    } catch (requestError: unknown) {
      setError(getErrorMessage(requestError));
    } finally {
      setLoading(false);
    }
  }, [days]);

  useEffect(() => {
    void load();
  }, [load]);

  return (
    <section className="card expiring-card">
      <div className="expiring-header">
        <div>
          <h2 className="card-title">Expiring patents</h2>
          <p className="card-description">Review portfolio items approaching their expiry window.</p>
        </div>
        <div className="expiring-controls">
          <label className="sr-only" htmlFor="expiring-days">
            Days until expiry
          </label>
          <input
            id="expiring-days"
            type="number"
            min={1}
            max={3650}
            value={daysInput}
            onChange={(event) => setDaysInput(Number(event.target.value))}
          />
          <span className="expiring-suffix">days</span>
          <button
            type="button"
            className="button button-secondary button-small"
            onClick={() => setDays(daysInput)}
            disabled={loading}
          >
            <Icon name="search" size={14} />
            Check
          </button>
        </div>
      </div>
      {error ? (
        <InlineError message={error} onRetry={() => void load()} />
      ) : loading ? (
        <div className="expiring-loading">
          <span className="skeleton skeleton-line" />
          <span className="skeleton skeleton-line" />
        </div>
      ) : patents.length === 0 ? (
        <p className="expiring-empty">No patents are set to expire within {days} days.</p>
      ) : (
        <div className="table-wrapper expiring-table">
          <table aria-label="Expiring patents">
            <thead>
              <tr>
                <th scope="col">Patent</th>
                <th scope="col">Number</th>
                <th scope="col">Expiry date</th>
                <th scope="col">Days left</th>
                <th scope="col">Status</th>
              </tr>
            </thead>
            <tbody>
              {patents.map((patent, index) => {
                const expiry = patent.expiryDate ? new Date(patent.expiryDate) : null;
                const computedDays =
                  expiry && !Number.isNaN(expiry.getTime())
                    ? Math.ceil((expiry.getTime() - Date.now()) / 86400000)
                    : patent.daysUntilExpiry;
                return (
                  <tr key={String(patent.id ?? index)}>
                    <td>{String(patent.title ?? "Untitled patent")}</td>
                    <td>{String(patent.patentNumber ?? "—")}</td>
                    <td>{formatDate(patent.expiryDate)}</td>
                    <td>
                      <span className="expiry-days">
                        <Icon name="warning" size={14} />
                        {computedDays !== undefined ? `${computedDays} days` : "—"}
                      </span>
                    </td>
                    <td>
                      <StatusBadge status={patent.status} />
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

export default function PatentsPage() {
  return (
    <ResourcePage<Patent>
      title="Patents"
      description="Track patent filings, grants, portfolio status, and upcoming expirations."
      eyebrow="Outputs"
      endpoint="/patents"
      singular="Patent"
      columns={columns}
      fields={fields}
      filters={filters}
      searchPlaceholder="Search patents by title, number, or inventor"
      createLabel="New patent"
      beforeTable={<ExpiringPatents />}
    />
  );
}
