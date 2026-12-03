import type { ReactNode } from "react";
import type { EntityRow, TableColumn } from "../types";
import { displayValue, getValue } from "../utils/data";
import { Icon } from "./Icon";

interface DataTableProps<T extends EntityRow> {
  columns: TableColumn<T>[];
  rows: T[];
  loading: boolean;
  error: string | null;
  onRetry?: () => void;
  actions?: (row: T) => ReactNode;
  page: number;
  size: number;
  totalPages: number;
  totalElements: number;
  onPageChange: (page: number) => void;
  emptyMessage?: string;
  actionsLabel?: string;
  tableLabel?: string;
}

export function DataTable<T extends EntityRow>({
  columns,
  rows,
  loading,
  error,
  onRetry,
  actions,
  page,
  size,
  totalPages,
  totalElements,
  onPageChange,
  emptyMessage = "No records found",
  actionsLabel = "Actions",
  tableLabel = "Records"
}: DataTableProps<T>) {
  if (error) {
    return (
      <div className="table-state" role="alert">
        <span className="table-state-icon">
          <Icon name="warning" size={22} />
        </span>
        <div>
          <h3>Unable to load data</h3>
          <p>{error}</p>
        </div>
        {onRetry ? (
          <button type="button" className="button button-secondary button-small" onClick={onRetry}>
            <Icon name="refresh" size={15} />
            Retry
          </button>
        ) : null}
      </div>
    );
  }

  const start = totalElements === 0 ? 0 : page * size + 1;
  const end = Math.min((page + 1) * size, totalElements);
  const pageStart = Math.max(0, Math.min(page - 2, totalPages - 5));
  const pageEnd = Math.min(totalPages, pageStart + 5);
  const pages: number[] = [];
  for (let index = pageStart; index < pageEnd; index += 1) {
    pages.push(index);
  }

  return (
    <div className="data-table">
      <div className="table-wrapper">
        <table aria-label={tableLabel}>
          <thead>
            <tr>
              {columns.map((column) => (
                <th
                  key={column.key}
                  scope="col"
                  className={column.className}
                  style={column.align ? { textAlign: column.align } : undefined}
                >
                  {column.header}
                </th>
              ))}
              {actions ? (
                <th scope="col" className="actions-column">
                  {actionsLabel}
                </th>
              ) : null}
            </tr>
          </thead>
          <tbody>
            {loading
              ? Array.from({ length: 5 }).map((_, rowIndex) => (
                  <tr key={`skeleton-${rowIndex}`} className="skeleton-row">
                    {columns.map((column) => (
                      <td key={column.key} style={column.align ? { textAlign: column.align } : undefined}>
                        <span className="skeleton skeleton-cell" />
                      </td>
                    ))}
                    {actions ? (
                      <td className="actions-column">
                        <span className="skeleton skeleton-cell skeleton-actions" />
                      </td>
                    ) : null}
                  </tr>
                ))
              : rows.map((row, rowIndex) => (
                  <tr key={String(row.id ?? `${page}-${rowIndex}`)}>
                    {columns.map((column) => (
                      <td
                        key={column.key}
                        className={column.className}
                        style={column.align ? { textAlign: column.align } : undefined}
                      >
                        {column.render ? column.render(row) : displayValue(getValue(row, column.key))}
                      </td>
                    ))}
                    {actions ? <td className="actions-column">{actions(row)}</td> : null}
                  </tr>
                ))}
            {!loading && rows.length === 0 ? (
              <tr>
                <td colSpan={columns.length + (actions ? 1 : 0)} className="table-empty">
                  {emptyMessage}
                </td>
              </tr>
            ) : null}
          </tbody>
        </table>
      </div>
      <div className="table-footer">
        <span className="table-summary">
          {totalElements > 0 ? `Showing ${start}–${end} of ${totalElements}` : "No results"}
        </span>
        {totalPages > 1 ? (
          <nav className="pagination" aria-label="Pagination">
            <button
              type="button"
              className="pagination-button"
              onClick={() => onPageChange(page - 1)}
              disabled={page <= 0 || loading}
              aria-label="Previous page"
            >
              <Icon name="chevron-left" size={16} />
            </button>
            {pages.map((pageNumber) => (
              <button
                key={pageNumber}
                type="button"
                className={`pagination-button ${pageNumber === page ? "is-active" : ""}`}
                onClick={() => onPageChange(pageNumber)}
                disabled={loading}
                aria-label={`Page ${pageNumber + 1}`}
                aria-current={pageNumber === page ? "page" : undefined}
              >
                {pageNumber + 1}
              </button>
            ))}
            <button
              type="button"
              className="pagination-button"
              onClick={() => onPageChange(page + 1)}
              disabled={page >= totalPages - 1 || loading}
              aria-label="Next page"
            >
              <Icon name="chevron-right" size={16} />
            </button>
          </nav>
        ) : null}
      </div>
    </div>
  );
}
