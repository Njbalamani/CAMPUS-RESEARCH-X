import { Icon } from "./Icon";
import type { IconName } from "./Icon";

interface KpiCardProps {
  label: string;
  value: string | number;
  hint?: string;
  icon?: IconName;
  tone?: "blue" | "green" | "amber" | "violet" | "rose" | "cyan";
  loading?: boolean;
}

export function KpiCard({ label, value, hint, icon, tone = "blue", loading = false }: KpiCardProps) {
  return (
    <article className={`kpi-card kpi-${tone}`}>
      <div className="kpi-heading">
        <span className="kpi-label">{label}</span>
        {icon ? (
          <span className="kpi-icon" aria-hidden="true">
            <Icon name={icon} size={18} />
          </span>
        ) : null}
      </div>
      {loading ? <span className="skeleton skeleton-value" /> : <span className="kpi-value">{value}</span>}
      {hint ? <span className="kpi-hint">{hint}</span> : null}
    </article>
  );
}
