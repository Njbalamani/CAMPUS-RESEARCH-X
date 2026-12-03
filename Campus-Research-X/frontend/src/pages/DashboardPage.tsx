import { useCallback, useEffect, useState } from "react";
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis
} from "recharts";
import type { DashboardAnalytics } from "../types";
import { api, getErrorMessage } from "../services/api";
import { useAuth } from "../context/AuthContext";
import { ChartCard } from "../components/ChartCard";
import { Icon } from "../components/Icon";
import { KpiCard } from "../components/KpiCard";
import { PageHeader } from "../components/PageHeader";
import { InlineError } from "../components/States";
import { formatCurrency, formatNumber, formatPercent } from "../utils/format";

const CHART_COLORS = ["#2563eb", "#0ea5e9", "#14b8a6", "#8b5cf6", "#f59e0b", "#ef4444", "#ec4899", "#64748b"];

const TOOLTIP_STYLE = {
  border: "1px solid #e2e8f0",
  borderRadius: 10,
  boxShadow: "0 10px 25px rgba(15, 23, 42, 0.12)",
  fontSize: 12
};

export default function DashboardPage() {
  const { user } = useAuth();
  const [analytics, setAnalytics] = useState<DashboardAnalytics | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const payload = await api.get<DashboardAnalytics>("/analytics/dashboard");
      setAnalytics(payload);
    } catch (requestError: unknown) {
      setError(getErrorMessage(requestError));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const departmentData = analytics?.departmentActivity ?? [];
  const publicationData = analytics?.publicationStats ?? [];
  const patentData = analytics?.patentStats ?? [];
  const monthlyData = analytics?.monthlyTrend ?? [];
  const budgetData = analytics?.budgetUtilization ?? [];
  const firstName = user?.fullName?.split(" ")[0] ?? "researcher";
  const valueOrDash = (value: number | undefined) => (analytics ? formatNumber(value ?? 0) : "—");

  return (
    <div className="page">
      <PageHeader
        eyebrow="Analytics"
        title="Research overview"
        description={`Welcome back, ${firstName}. Here is the latest institutional research activity.`}
        actions={
          <button type="button" className="button button-secondary" onClick={() => void load()} disabled={loading}>
            <Icon name="refresh" size={16} />
            Refresh
          </button>
        }
      />
      {error ? <InlineError message={error} onRetry={() => void load()} /> : null}
      <section className="kpi-grid" aria-label="Key performance indicators">
        <KpiCard
          label="Total projects"
          value={valueOrDash(analytics?.totalProjects)}
          hint="Across all departments"
          icon="folder"
          tone="blue"
          loading={loading && !analytics}
        />
        <KpiCard
          label="Active projects"
          value={valueOrDash(analytics?.activeProjects)}
          hint="Currently in delivery"
          icon="flag"
          tone="green"
          loading={loading && !analytics}
        />
        <KpiCard
          label="Completed projects"
          value={valueOrDash(analytics?.completedProjects)}
          hint="Closed successfully"
          icon="check"
          tone="cyan"
          loading={loading && !analytics}
        />
        <KpiCard
          label="Pending applications"
          value={valueOrDash(analytics?.pendingGrantApplications)}
          hint="Awaiting evaluation"
          icon="clipboard"
          tone="amber"
          loading={loading && !analytics}
        />
        <KpiCard
          label="Approved funding"
          value={analytics ? formatCurrency(analytics.totalApprovedFunding) : "—"}
          hint="Total grant value"
          icon="wallet"
          tone="violet"
          loading={loading && !analytics}
        />
        <KpiCard
          label="Publications"
          value={valueOrDash(analytics?.publicationsCount)}
          hint="Recorded research output"
          icon="book"
          tone="blue"
          loading={loading && !analytics}
        />
        <KpiCard
          label="Patents"
          value={valueOrDash(analytics?.patentsCount)}
          hint="Portfolio filings"
          icon="shield"
          tone="rose"
          loading={loading && !analytics}
        />
        <KpiCard
          label="Active researchers"
          value={valueOrDash(analytics?.activeResearchers)}
          hint="Engaged across projects"
          icon="users"
          tone="green"
          loading={loading && !analytics}
        />
      </section>

      <div className="chart-grid">
        <ChartCard
          title="Department activity"
          description="Projects delivered by department"
          loading={loading && !analytics}
          empty={departmentData.length === 0}
        >
          <ResponsiveContainer width="100%" height={280}>
            <BarChart data={departmentData} margin={{ top: 8, right: 8, left: -16, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
              <XAxis dataKey="name" tick={{ fontSize: 11, fill: "#64748b" }} axisLine={false} tickLine={false} />
              <YAxis tick={{ fontSize: 11, fill: "#64748b" }} axisLine={false} tickLine={false} allowDecimals={false} />
              <Tooltip contentStyle={TOOLTIP_STYLE} />
              <Bar dataKey="projects" name="Projects" fill="#2563eb" radius={[6, 6, 0, 0]} maxBarSize={44} />
            </BarChart>
          </ResponsiveContainer>
        </ChartCard>

        <ChartCard
          title="Publication mix"
          description="Output by publication type"
          loading={loading && !analytics}
          empty={publicationData.length === 0}
        >
          <ResponsiveContainer width="100%" height={280}>
            <PieChart>
              <Pie
                data={publicationData}
                dataKey="count"
                nameKey="name"
                cx="50%"
                cy="50%"
                innerRadius={58}
                outerRadius={96}
                paddingAngle={3}
              >
                {publicationData.map((entry, index) => (
                  <Cell key={`${entry.name}-${index}`} fill={CHART_COLORS[index % CHART_COLORS.length]} />
                ))}
              </Pie>
              <Tooltip contentStyle={TOOLTIP_STYLE} />
              <Legend verticalAlign="bottom" height={30} iconType="circle" />
            </PieChart>
          </ResponsiveContainer>
        </ChartCard>

        <ChartCard
          title="Monthly momentum"
          description="Projects and grants over time"
          className="chart-wide"
          loading={loading && !analytics}
          empty={monthlyData.length === 0}
        >
          <ResponsiveContainer width="100%" height={280}>
            <AreaChart data={monthlyData} margin={{ top: 8, right: 8, left: -16, bottom: 0 }}>
              <defs>
                <linearGradient id="projectsGradient" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="5%" stopColor="#2563eb" stopOpacity={0.28} />
                  <stop offset="95%" stopColor="#2563eb" stopOpacity={0} />
                </linearGradient>
                <linearGradient id="grantsGradient" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="5%" stopColor="#14b8a6" stopOpacity={0.25} />
                  <stop offset="95%" stopColor="#14b8a6" stopOpacity={0} />
                </linearGradient>
              </defs>
              <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
              <XAxis dataKey="month" tick={{ fontSize: 11, fill: "#64748b" }} axisLine={false} tickLine={false} />
              <YAxis tick={{ fontSize: 11, fill: "#64748b" }} axisLine={false} tickLine={false} allowDecimals={false} />
              <Tooltip contentStyle={TOOLTIP_STYLE} />
              <Legend verticalAlign="top" height={30} iconType="circle" />
              <Area
                type="monotone"
                dataKey="projects"
                name="Projects"
                stroke="#2563eb"
                strokeWidth={2}
                fill="url(#projectsGradient)"
              />
              <Area
                type="monotone"
                dataKey="grants"
                name="Grants"
                stroke="#14b8a6"
                strokeWidth={2}
                fill="url(#grantsGradient)"
              />
            </AreaChart>
          </ResponsiveContainer>
        </ChartCard>

        <ChartCard
          title="Patent portfolio"
          description="Filings by status"
          loading={loading && !analytics}
          empty={patentData.length === 0}
        >
          <ResponsiveContainer width="100%" height={280}>
            <BarChart data={patentData} layout="vertical" margin={{ top: 8, right: 12, left: 12, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" horizontal={false} />
              <XAxis type="number" tick={{ fontSize: 11, fill: "#64748b" }} axisLine={false} tickLine={false} allowDecimals={false} />
              <YAxis
                type="category"
                dataKey="name"
                width={92}
                tick={{ fontSize: 11, fill: "#64748b" }}
                axisLine={false}
                tickLine={false}
              />
              <Tooltip contentStyle={TOOLTIP_STYLE} />
              <Bar dataKey="count" name="Patents" fill="#8b5cf6" radius={[0, 6, 6, 0]} maxBarSize={26} />
            </BarChart>
          </ResponsiveContainer>
        </ChartCard>

        <ChartCard
          title="Budget utilization"
          description="Approved budget consumed by active projects"
          loading={loading && !analytics}
          empty={budgetData.length === 0}
        >
          <div className="utilization-list">
            {budgetData.map((item, index) => {
              const percentage = Math.min(100, Math.max(0, Number(item.utilizationPercentage) || 0));
              return (
                <div className="utilization-item" key={`${item.project}-${index}`}>
                  <div className="utilization-meta">
                    <span>{item.project}</span>
                    <strong>{formatPercent(percentage)}</strong>
                  </div>
                  <div className="progress-track" aria-hidden="true">
                    <span
                      className={`progress-fill ${percentage >= 90 ? "is-critical" : percentage >= 70 ? "is-warning" : ""}`}
                      style={{ width: `${percentage}%` }}
                    />
                  </div>
                </div>
              );
            })}
          </div>
        </ChartCard>
      </div>
    </div>
  );
}
