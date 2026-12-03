import type { FilterConfig, FormFieldConfig, Publication, TableColumn } from "../types";
import { ResourcePage } from "../components/ResourcePage";
import { StatusBadge } from "../components/Badge";
import { WorkflowButton } from "../components/WorkflowButton";
import { useToast } from "../context/ToastContext";
import { getErrorMessage } from "../services/api";
import { runWorkflow } from "../services/resources";
import { normalizeStatus } from "../utils/data";
import { formatDate } from "../utils/format";

const statuses = [
  { label: "Draft", value: "DRAFT" },
  { label: "Submitted", value: "SUBMITTED" },
  { label: "Under review", value: "UNDER_REVIEW" },
  { label: "Approved", value: "APPROVED" },
  { label: "Published", value: "PUBLISHED" },
  { label: "Rejected", value: "REJECTED" }
];

const columns: TableColumn<Publication>[] = [
  {
    key: "title",
    header: "Publication",
    render: (row) => (
      <div className="cell-stack">
        <strong>{String(row.title ?? "Untitled publication")}</strong>
        <span>{String(row.journal ?? "Journal pending")}</span>
      </div>
    )
  },
  {
    key: "authors",
    header: "Authors",
    render: (row) => (
      <span className="cell-clamp" title={String(row.authors ?? "")}>
        {String(row.authors ?? "—")}
      </span>
    )
  },
  { key: "doi", header: "DOI" },
  {
    key: "publicationDate",
    header: "Published",
    render: (row) => formatDate(row.publicationDate)
  },
  {
    key: "citationCount",
    header: "Citations",
    render: (row) => String(row.citationCount ?? 0)
  },
  { key: "status", header: "Status", render: (row) => <StatusBadge status={row.status} /> }
];

const fields: FormFieldConfig[] = [
  { name: "title", label: "Publication title", required: true, colSpan: 2, placeholder: "Full publication title" },
  { name: "authors", label: "Authors", colSpan: 2, placeholder: "Author names, comma separated" },
  { name: "journal", label: "Journal or venue", required: true, placeholder: "Journal of Computing Research" },
  { name: "doi", label: "DOI", placeholder: "10.1000/example" },
  { name: "publicationDate", label: "Publication date", type: "date" },
  { name: "citationCount", label: "Citation count", type: "number", min: 0 },
  {
    name: "status",
    label: "Status",
    type: "select",
    required: true,
    defaultValue: "DRAFT",
    options: statuses
  },
  {
    name: "abstract",
    label: "Abstract",
    type: "textarea",
    colSpan: 2,
    placeholder: "Publication abstract"
  }
];

const filters: FilterConfig[] = [
  {
    name: "status",
    label: "All statuses",
    options: statuses
  }
];

export default function PublicationsPage() {
  const toast = useToast();

  const run = async (
    row: Publication,
    action: string,
    successMessage: string,
    refresh: () => void
  ) => {
    if (row.id === undefined) {
      return;
    }
    try {
      await runWorkflow(`/publications/${row.id}/${action}`);
      toast.success(successMessage);
      refresh();
    } catch (error: unknown) {
      toast.error(getErrorMessage(error));
    }
  };

  return (
    <ResourcePage<Publication>
      title="Publications"
      description="Capture research outputs and route publications through institutional approval."
      eyebrow="Outputs"
      endpoint="/publications"
      singular="Publication"
      columns={columns}
      fields={fields}
      filters={filters}
      searchPlaceholder="Search publications by title, author, journal, or DOI"
      createLabel="New publication"
      rowActions={(row, refresh) => {
        const status = normalizeStatus(row.status);
        return (
          <>
            {["", "DRAFT", "NEW"].includes(status) ? (
              <WorkflowButton
                label="Submit"
                icon="upload"
                onRun={() => run(row, "submit", "Publication submitted for approval.", refresh)}
              />
            ) : null}
            {["SUBMITTED", "UNDER_REVIEW", "PENDING"].includes(status) ? (
              <WorkflowButton
                label="Approve"
                tone="primary"
                icon="check"
                onRun={() => run(row, "approve", "Publication approved.", refresh)}
              />
            ) : null}
          </>
        );
      }}
    />
  );
}
