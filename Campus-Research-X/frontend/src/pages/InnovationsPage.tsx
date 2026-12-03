import type { FilterConfig, FormFieldConfig, Innovation, TableColumn } from "../types";
import { ResourcePage } from "../components/ResourcePage";
import { StatusBadge } from "../components/Badge";
import { referenceLabel } from "../utils/data";
import { formatDate } from "../utils/format";

const statuses = [
  { label: "Idea", value: "IDEA" },
  { label: "Prototype", value: "PROTOTYPE" },
  { label: "In development", value: "IN_DEVELOPMENT" },
  { label: "Completed", value: "COMPLETED" },
  { label: "Commercialized", value: "COMMERCIALIZED" }
];

const columns: TableColumn<Innovation>[] = [
  {
    key: "title",
    header: "Innovation",
    render: (row) => (
      <div className="cell-stack">
        <strong>{String(row.title ?? "Untitled innovation")}</strong>
        <span>{String(row.category ?? "General")}</span>
      </div>
    )
  },
  {
    key: "owner",
    header: "Owner",
    render: (row) => referenceLabel(row, "ownerResearcherName", "ownerResearcher", "researcher")
  },
  {
    key: "developmentDate",
    header: "Development date",
    render: (row) => formatDate(row.developmentDate)
  },
  {
    key: "description",
    header: "Description",
    render: (row) => (
      <span className="cell-clamp" title={String(row.description ?? "")}>
        {String(row.description ?? "—")}
      </span>
    )
  },
  { key: "status", header: "Status", render: (row) => <StatusBadge status={row.status} /> }
];

const fields: FormFieldConfig[] = [
  { name: "title", label: "Innovation title", required: true, colSpan: 2, placeholder: "Innovation title" },
  { name: "category", label: "Category", required: true, placeholder: "Medical technology" },
  {
    name: "ownerResearcherId",
    label: "Owner",
    type: "select",
    numeric: true,
    lookup: { endpoint: "/researchers", labelKey: "fullName" },
    placeholder: "Select a researcher"
  },
  { name: "developmentDate", label: "Development date", type: "date" },
  {
    name: "status",
    label: "Status",
    type: "select",
    required: true,
    defaultValue: "IDEA",
    options: statuses
  },
  {
    name: "description",
    label: "Description",
    type: "textarea",
    colSpan: 2,
    placeholder: "Problem addressed, novelty, and development stage"
  }
];

const filters: FilterConfig[] = [
  {
    name: "status",
    label: "All statuses",
    options: statuses
  }
];

export default function InnovationsPage() {
  return (
    <ResourcePage<Innovation>
      title="Innovations"
      description="Showcase translational research and track progress from idea to commercialization."
      eyebrow="Outputs"
      endpoint="/innovations"
      singular="Innovation"
      columns={columns}
      fields={fields}
      filters={filters}
      searchPlaceholder="Search innovations by title or category"
      createLabel="New innovation"
    />
  );
}
