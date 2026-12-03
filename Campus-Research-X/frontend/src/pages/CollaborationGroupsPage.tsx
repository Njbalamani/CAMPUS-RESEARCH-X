import type {
  CollaborationGroup,
  FilterConfig,
  FormFieldConfig,
  TableColumn
} from "../types";
import { ResourcePage } from "../components/ResourcePage";
import { StatusBadge } from "../components/Badge";
import { referenceLabel } from "../utils/data";

const statuses = [
  { label: "Active", value: "ACTIVE" },
  { label: "Inactive", value: "INACTIVE" },
  { label: "Archived", value: "ARCHIVED" }
];

const columns: TableColumn<CollaborationGroup>[] = [
  { key: "name", header: "Collaboration group" },
  {
    key: "lead",
    header: "Lead researcher",
    render: (row) => referenceLabel(row, "leadResearcherName", "leadResearcher")
  },
  {
    key: "members",
    header: "Members",
    render: (row) => (
      <span className="cell-clamp" title={String(row.members ?? "")}>
        {String(row.members ?? "—")}
      </span>
    )
  },
  {
    key: "memberCount",
    header: "Member count",
    render: (row) => String(row.memberCount ?? "—")
  },
  {
    key: "description",
    header: "Focus",
    render: (row) => (
      <span className="cell-clamp" title={String(row.description ?? "")}>
        {String(row.description ?? "—")}
      </span>
    )
  },
  { key: "status", header: "Status", render: (row) => <StatusBadge status={row.status} /> }
];

const fields: FormFieldConfig[] = [
  { name: "name", label: "Group name", required: true, colSpan: 2, placeholder: "Collaboration group name" },
  {
    name: "leadResearcherId",
    label: "Lead researcher",
    type: "select",
    required: true,
    numeric: true,
    lookup: { endpoint: "/researchers", labelKey: "fullName" },
    placeholder: "Select a researcher"
  },
  { name: "memberCount", label: "Member count", type: "number", min: 0 },
  {
    name: "members",
    label: "Members",
    type: "textarea",
    colSpan: 2,
    placeholder: "Member names or institutions, one per line"
  },
  {
    name: "description",
    label: "Research focus",
    type: "textarea",
    colSpan: 2,
    placeholder: "Shared research theme and collaboration objectives"
  },
  {
    name: "status",
    label: "Status",
    type: "select",
    required: true,
    defaultValue: "ACTIVE",
    options: statuses
  }
];

const filters: FilterConfig[] = [
  {
    name: "status",
    label: "All statuses",
    options: statuses
  }
];

export default function CollaborationGroupsPage() {
  return (
    <ResourcePage<CollaborationGroup>
      title="Collaboration groups"
      description="Organize cross-disciplinary research teams and shared initiatives."
      eyebrow="Research"
      endpoint="/collaborations/groups"
      singular="Collaboration group"
      columns={columns}
      fields={fields}
      filters={filters}
      searchPlaceholder="Search groups by name or research focus"
      createLabel="New group"
    />
  );
}
