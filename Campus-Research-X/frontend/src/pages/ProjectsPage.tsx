import type { FilterConfig, FormFieldConfig, Project, TableColumn } from "../types";
import { ResourcePage } from "../components/ResourcePage";
import { StatusBadge } from "../components/Badge";
import { WorkflowButton } from "../components/WorkflowButton";
import { useToast } from "../context/ToastContext";
import { getErrorMessage } from "../services/api";
import { runWorkflow } from "../services/resources";
import { normalizeStatus, referenceLabel } from "../utils/data";
import { formatCurrency, formatDate } from "../utils/format";

const statuses = [
  { label: "Draft", value: "DRAFT" },
  { label: "Planning", value: "PLANNING" },
  { label: "Submitted", value: "SUBMITTED" },
  { label: "Approved", value: "APPROVED" },
  { label: "Active", value: "ACTIVE" },
  { label: "In progress", value: "IN_PROGRESS" },
  { label: "Completed", value: "COMPLETED" },
  { label: "On hold", value: "ON_HOLD" },
  { label: "Cancelled", value: "CANCELLED" }
];

const columns: TableColumn<Project>[] = [
  {
    key: "title",
    header: "Project",
    render: (row) => (
      <div className="cell-stack">
        <strong>{String(row.title ?? "Untitled project")}</strong>
        <span>{referenceLabel(row, "fundingSource")}</span>
      </div>
    )
  },
  {
    key: "department",
    header: "Department",
    render: (row) => referenceLabel(row, "departmentName", "department")
  },
  {
    key: "lead",
    header: "Lead researcher",
    render: (row) => referenceLabel(row, "leadResearcherName", "leadResearcher", "principalInvestigator")
  },
  {
    key: "budget",
    header: "Budget",
    render: (row) => formatCurrency(row.budget)
  },
  {
    key: "endDate",
    header: "End date",
    render: (row) => formatDate(row.endDate)
  },
  { key: "status", header: "Status", render: (row) => <StatusBadge status={row.status} /> }
];

const fields: FormFieldConfig[] = [
  { name: "title", label: "Project title", required: true, colSpan: 2, placeholder: "Project title" },
  {
    name: "departmentId",
    label: "Department",
    type: "select",
    numeric: true,
    lookup: { endpoint: "/departments", labelKey: "name" },
    placeholder: "Select a department"
  },
  {
    name: "leadResearcherId",
    label: "Lead researcher",
    type: "select",
    numeric: true,
    lookup: { endpoint: "/researchers", labelKey: "fullName" },
    placeholder: "Select a researcher"
  },
  { name: "startDate", label: "Start date", type: "date" },
  { name: "endDate", label: "End date", type: "date" },
  { name: "budget", label: "Budget", type: "number", min: 0, step: 1000, placeholder: "0" },
  { name: "fundingSource", label: "Funding source", placeholder: "National Science Foundation" },
  { name: "progress", label: "Progress (%)", type: "number", min: 0, max: 100, placeholder: "0" },
  {
    name: "status",
    label: "Status",
    type: "select",
    required: true,
    defaultValue: "DRAFT",
    options: statuses
  },
  {
    name: "description",
    label: "Description",
    type: "textarea",
    colSpan: 2,
    placeholder: "Project objectives, scope, and expected outcomes"
  }
];

const filters: FilterConfig[] = [
  {
    name: "status",
    label: "All statuses",
    options: statuses
  }
];

export default function ProjectsPage() {
  const toast = useToast();

  const run = async (
    row: Project,
    action: string,
    successMessage: string,
    refresh: () => void
  ) => {
    if (row.id === undefined) {
      return;
    }
    try {
      await runWorkflow(`/projects/${row.id}/${action}`);
      toast.success(successMessage);
      refresh();
    } catch (error: unknown) {
      toast.error(getErrorMessage(error));
    }
  };

  return (
    <ResourcePage<Project>
      title="Projects"
      description="Track research projects through submission, approval, delivery, and completion."
      eyebrow="Research"
      endpoint="/projects"
      singular="Project"
      columns={columns}
      fields={fields}
      filters={filters}
      searchPlaceholder="Search projects by title or funder"
      createLabel="New project"
      exportPath="/projects/export"
      exportLabel="Export CSV"
      rowActions={(row, refresh) => {
        const status = normalizeStatus(row.status);
        return (
          <>
            {["", "DRAFT", "PLANNING", "NEW"].includes(status) ? (
              <WorkflowButton
                label="Submit"
                tone="secondary"
                icon="upload"
                onRun={() => run(row, "submit", "Project submitted for approval.", refresh)}
              />
            ) : null}
            {["SUBMITTED", "UNDER_REVIEW", "PENDING", "PENDING_APPROVAL", "REVIEW"].includes(status) ? (
              <WorkflowButton
                label="Approve"
                tone="primary"
                icon="check"
                onRun={() => run(row, "approve", "Project approved.", refresh)}
              />
            ) : null}
            {["APPROVED", "ACTIVE", "IN_PROGRESS", "ONGOING"].includes(status) ? (
              <WorkflowButton
                label="Complete"
                tone="primary"
                icon="check"
                onRun={() => run(row, "complete", "Project marked complete.", refresh)}
              />
            ) : null}
          </>
        );
      }}
    />
  );
}
