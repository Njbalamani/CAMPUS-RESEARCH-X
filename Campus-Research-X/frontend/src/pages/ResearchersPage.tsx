import type { FilterConfig, FormFieldConfig, Researcher, TableColumn } from "../types";
import { ResourcePage } from "../components/ResourcePage";
import { StatusBadge } from "../components/Badge";
import { formatDate } from "../utils/format";
import { referenceLabel } from "../utils/data";

const columns: TableColumn<Researcher>[] = [
  { key: "fullName", header: "Researcher" },
  { key: "email", header: "Email" },
  { key: "designation", header: "Designation" },
  {
    key: "department",
    header: "Department",
    render: (row) => referenceLabel(row, "departmentName", "department")
  },
  {
    key: "specialization",
    header: "Specialization"
  },
  {
    key: "joinDate",
    header: "Joined",
    render: (row) => formatDate(row.joinDate)
  },
  { key: "status", header: "Status", render: (row) => <StatusBadge status={row.status} /> }
];

const fields: FormFieldConfig[] = [
  { name: "fullName", label: "Full name", required: true, placeholder: "Dr. Ada Lovelace" },
  { name: "email", label: "Email address", type: "email", required: true, placeholder: "researcher@campus.edu" },
  { name: "phone", label: "Phone", type: "text", placeholder: "+1 555 0100" },
  {
    name: "departmentId",
    label: "Department",
    type: "select",
    required: true,
    numeric: true,
    lookup: { endpoint: "/departments", labelKey: "name" },
    placeholder: "Select a department"
  },
  { name: "designation", label: "Designation", placeholder: "Associate Professor" },
  { name: "specialization", label: "Specialization", placeholder: "Computational biology" },
  { name: "joinDate", label: "Join date", type: "date" },
  {
    name: "status",
    label: "Status",
    type: "select",
    required: true,
    defaultValue: "ACTIVE",
    options: [
      { label: "Active", value: "ACTIVE" },
      { label: "Inactive", value: "INACTIVE" },
      { label: "On leave", value: "ON_LEAVE" }
    ]
  }
];

const filters: FilterConfig[] = [
  {
    name: "status",
    label: "All statuses",
    options: [
      { label: "Active", value: "ACTIVE" },
      { label: "Inactive", value: "INACTIVE" },
      { label: "On leave", value: "ON_LEAVE" }
    ]
  }
];

export default function ResearchersPage() {
  return (
    <ResourcePage<Researcher>
      title="Researchers"
      description="Manage faculty, research staff, and their departmental affiliations."
      eyebrow="Research"
      endpoint="/researchers"
      singular="Researcher"
      columns={columns}
      fields={fields}
      filters={filters}
      searchPlaceholder="Search by name, email, or specialization"
      createLabel="New researcher"
    />
  );
}
