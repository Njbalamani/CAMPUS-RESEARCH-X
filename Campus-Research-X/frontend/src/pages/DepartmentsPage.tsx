import type { Department, FilterConfig, FormFieldConfig, TableColumn } from "../types";
import { ResourcePage } from "../components/ResourcePage";
import { StatusBadge } from "../components/Badge";
import { referenceLabel } from "../utils/data";

const columns: TableColumn<Department>[] = [
  { key: "name", header: "Department" },
  { key: "code", header: "Code" },
  { key: "faculty", header: "Faculty" },
  {
    key: "headResearcher",
    header: "Department head",
    render: (row) => referenceLabel(row, "headResearcherName", "headResearcher")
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
  { name: "name", label: "Department name", required: true, placeholder: "Computer Science" },
  { name: "code", label: "Department code", required: true, placeholder: "CS" },
  { name: "faculty", label: "Faculty", placeholder: "Faculty of Engineering" },
  {
    name: "headResearcherId",
    label: "Department head",
    type: "select",
    numeric: true,
    lookup: { endpoint: "/researchers", labelKey: "fullName" },
    placeholder: "Select a researcher"
  },
  {
    name: "status",
    label: "Status",
    type: "select",
    required: true,
    defaultValue: "ACTIVE",
    options: [
      { label: "Active", value: "ACTIVE" },
      { label: "Inactive", value: "INACTIVE" }
    ]
  },
  {
    name: "description",
    label: "Description",
    type: "textarea",
    colSpan: 2,
    placeholder: "Brief description of the department and its research focus"
  }
];

const filters: FilterConfig[] = [
  {
    name: "status",
    label: "All statuses",
    options: [
      { label: "Active", value: "ACTIVE" },
      { label: "Inactive", value: "INACTIVE" }
    ]
  }
];

export default function DepartmentsPage() {
  return (
    <ResourcePage<Department>
      title="Departments"
      description="Maintain academic departments, leadership, and research areas."
      eyebrow="Research"
      endpoint="/departments"
      singular="Department"
      columns={columns}
      fields={fields}
      filters={filters}
      searchPlaceholder="Search departments by name or code"
      createLabel="New department"
    />
  );
}
