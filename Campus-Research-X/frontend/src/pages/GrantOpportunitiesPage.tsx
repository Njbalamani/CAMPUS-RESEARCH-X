import type { FilterConfig, FormFieldConfig, GrantOpportunity, TableColumn } from "../types";
import { ResourcePage } from "../components/ResourcePage";
import { StatusBadge } from "../components/Badge";
import { formatCurrency, formatDate } from "../utils/format";

const statuses = [
  { label: "Open", value: "OPEN" },
  { label: "Upcoming", value: "UPCOMING" },
  { label: "Closed", value: "CLOSED" },
  { label: "Awarded", value: "AWARDED" }
];

const columns: TableColumn<GrantOpportunity>[] = [
  {
    key: "title",
    header: "Opportunity",
    render: (row) => (
      <div className="cell-stack">
        <strong>{String(row.title ?? "Untitled opportunity")}</strong>
        <span>{String(row.category ?? "General")}</span>
      </div>
    )
  },
  { key: "funder", header: "Funder" },
  {
    key: "amount",
    header: "Award range",
    render: (row) => {
      const minimum = row.amountMin ? formatCurrency(row.amountMin) : "—";
      const maximum = row.amountMax ? formatCurrency(row.amountMax) : "—";
      return `${minimum} – ${maximum}`;
    }
  },
  {
    key: "deadline",
    header: "Deadline",
    render: (row) => formatDate(row.deadline)
  },
  { key: "status", header: "Status", render: (row) => <StatusBadge status={row.status} /> }
];

const fields: FormFieldConfig[] = [
  { name: "title", label: "Opportunity title", required: true, colSpan: 2, placeholder: "Research excellence grant" },
  { name: "funder", label: "Funding organization", required: true, placeholder: "National Science Foundation" },
  { name: "category", label: "Category", placeholder: "Health sciences" },
  { name: "amountMin", label: "Minimum award", type: "number", min: 0, step: 1000 },
  { name: "amountMax", label: "Maximum award", type: "number", min: 0, step: 1000 },
  { name: "deadline", label: "Application deadline", type: "date", required: true },
  {
    name: "status",
    label: "Status",
    type: "select",
    required: true,
    defaultValue: "OPEN",
    options: statuses
  },
  {
    name: "description",
    label: "Description",
    type: "textarea",
    colSpan: 2,
    placeholder: "Eligibility, scope, and application guidance"
  }
];

const filters: FilterConfig[] = [
  {
    name: "status",
    label: "All statuses",
    options: statuses
  }
];

export default function GrantOpportunitiesPage() {
  return (
    <ResourcePage<GrantOpportunity>
      title="Grant opportunities"
      description="Maintain the funding opportunities available to research teams."
      eyebrow="Funding"
      endpoint="/grant-opportunities"
      singular="Grant opportunity"
      columns={columns}
      fields={fields}
      filters={filters}
      searchPlaceholder="Search opportunities by title, funder, or category"
      createLabel="New opportunity"
    />
  );
}
