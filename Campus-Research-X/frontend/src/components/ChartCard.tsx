import type { ReactNode } from "react";

interface ChartCardProps {
  title: string;
  description?: string;
  action?: ReactNode;
  loading?: boolean;
  empty?: boolean;
  emptyMessage?: string;
  children: ReactNode;
  className?: string;
}

export function ChartCard({
  title,
  description,
  action,
  loading = false,
  empty = false,
  emptyMessage = "No chart data available",
  children,
  className
}: ChartCardProps) {
  return (
    <section className={`card chart-card ${className ?? ""}`.trim()}>
      <header className="chart-card-header">
        <div>
          <h2 className="card-title">{title}</h2>
          {description ? <p className="card-description">{description}</p> : null}
        </div>
        {action ? <div className="chart-card-action">{action}</div> : null}
      </header>
      <div className="chart-body">
        {loading ? (
          <div className="chart-skeleton" aria-label="Loading chart">
            <span />
            <span />
            <span />
            <span />
            <span />
          </div>
        ) : empty ? (
          <div className="chart-empty">{emptyMessage}</div>
        ) : (
          children
        )}
      </div>
    </section>
  );
}
