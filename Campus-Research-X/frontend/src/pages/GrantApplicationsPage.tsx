import { useState } from "react";
import type { FormEvent } from "react";
import type {
  FilterConfig,
  FormFieldConfig,
  GrantApplication,
  TableColumn
} from "../types";
import { ResourcePage } from "../components/ResourcePage";
import { StatusBadge } from "../components/Badge";
import { WorkflowButton } from "../components/WorkflowButton";
import { FormField } from "../components/FormField";
import { Modal } from "../components/Modal";
import { useToast } from "../context/ToastContext";
import { getErrorMessage } from "../services/api";
import { runWorkflow } from "../services/resources";
import { normalizeStatus, referenceLabel } from "../utils/data";
import { formatCurrency, formatDate } from "../utils/format";

const statuses = [
  { label: "Draft", value: "DRAFT" },
  { label: "Submitted", value: "SUBMITTED" },
  { label: "Under review", value: "UNDER_REVIEW" },
  { label: "Evaluated", value: "EVALUATED" },
  { label: "Approved", value: "APPROVED" },
  { label: "Rejected", value: "REJECTED" },
  { label: "Awarded", value: "AWARDED" }
];

const columns: TableColumn<GrantApplication>[] = [
  {
    key: "project",
    header: "Application",
    render: (row) => (
      <div className="cell-stack">
        <strong>{referenceLabel(row, "projectTitle", "project", "title")}</strong>
        <span>{referenceLabel(row, "grantOpportunityTitle", "grantOpportunity", "opportunityTitle")}</span>
      </div>
    )
  },
  {
    key: "researcher",
    header: "Applicant",
    render: (row) => referenceLabel(row, "researcherName", "researcher", "applicantName")
  },
  {
    key: "requestedAmount",
    header: "Requested",
    render: (row) => formatCurrency(row.requestedAmount)
  },
  {
    key: "submissionDate",
    header: "Submitted",
    render: (row) => formatDate(row.submissionDate)
  },
  { key: "status", header: "Status", render: (row) => <StatusBadge status={row.status} /> }
];

const fields: FormFieldConfig[] = [
  {
    name: "grantOpportunityId",
    label: "Grant opportunity",
    type: "select",
    required: true,
    numeric: true,
    lookup: { endpoint: "/grant-opportunities", labelKey: "title" },
    placeholder: "Select an opportunity"
  },
  {
    name: "projectId",
    label: "Project",
    type: "select",
    required: true,
    numeric: true,
    lookup: { endpoint: "/projects", labelKey: "title" },
    placeholder: "Select a project"
  },
  {
    name: "researcherId",
    label: "Applicant",
    type: "select",
    required: true,
    numeric: true,
    lookup: { endpoint: "/researchers", labelKey: "fullName" },
    placeholder: "Select a researcher"
  },
  { name: "requestedAmount", label: "Requested amount", type: "number", min: 0, step: 1000, required: true },
  { name: "submissionDate", label: "Submission date", type: "date" },
  {
    name: "status",
    label: "Status",
    type: "select",
    required: true,
    defaultValue: "DRAFT",
    options: statuses
  },
  {
    name: "summary",
    label: "Application summary",
    type: "textarea",
    colSpan: 2,
    placeholder: "Summary of the proposed work and requested support"
  }
];

const filters: FilterConfig[] = [
  {
    name: "status",
    label: "All statuses",
    options: statuses
  }
];

interface EvaluateContext {
  row: GrantApplication;
  refresh: () => void;
}

export default function GrantApplicationsPage() {
  const toast = useToast();
  const [evaluateContext, setEvaluateContext] = useState<EvaluateContext | null>(null);
  const [score, setScore] = useState("");
  const [comments, setComments] = useState("");
  const [evaluateError, setEvaluateError] = useState<string | null>(null);
  const [evaluating, setEvaluating] = useState(false);

  const submitApplication = async (row: GrantApplication, refresh: () => void) => {
    if (row.id === undefined) {
      return;
    }
    try {
      await runWorkflow(`/grant-applications/${row.id}/submit`);
      toast.success("Grant application submitted.");
      refresh();
    } catch (error: unknown) {
      toast.error(getErrorMessage(error));
    }
  };

  const openEvaluate = (row: GrantApplication, refresh: () => void) => {
    setEvaluateContext({ row, refresh });
    setScore(String(row.score ?? ""));
    setComments(String(row.evaluationComments ?? ""));
    setEvaluateError(null);
  };

  const closeEvaluate = () => {
    if (evaluating) {
      return;
    }
    setEvaluateContext(null);
    setEvaluateError(null);
  };

  const handleEvaluate = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!evaluateContext?.row.id) {
      return;
    }
    setEvaluating(true);
    setEvaluateError(null);
    try {
      await runWorkflow(`/grant-applications/${evaluateContext.row.id}/evaluate`, {
        score: Number(score),
        comments: comments.trim()
      });
      toast.success("Grant application evaluated.");
      evaluateContext.refresh();
      setEvaluateContext(null);
    } catch (error: unknown) {
      const message = getErrorMessage(error);
      setEvaluateError(message);
      toast.error(message);
    } finally {
      setEvaluating(false);
    }
  };

  return (
    <>
      <ResourcePage<GrantApplication>
        title="Grant applications"
        description="Submit and evaluate applications against institutional funding opportunities."
        eyebrow="Funding"
        endpoint="/grant-applications"
        singular="Grant application"
        columns={columns}
        fields={fields}
        filters={filters}
        searchPlaceholder="Search applications by project, opportunity, or applicant"
        createLabel="New application"
        exportPath="/grant-applications/export"
        exportLabel="Export CSV"
        rowActions={(row, refresh) => {
          const status = normalizeStatus(row.status);
          return (
            <>
              {["", "DRAFT", "NEW", "PLANNING"].includes(status) ? (
                <WorkflowButton
                  label="Submit"
                  icon="upload"
                  onRun={() => submitApplication(row, refresh)}
                />
              ) : null}
              {["SUBMITTED", "UNDER_REVIEW", "PENDING", "PENDING_APPROVAL"].includes(status) ? (
                <button
                  type="button"
                  className="button button-primary button-small"
                  onClick={() => openEvaluate(row, refresh)}
                >
                  Evaluate
                </button>
              ) : null}
            </>
          );
        }}
      />
      <Modal
        open={evaluateContext !== null}
        title="Evaluate grant application"
        description={
          evaluateContext
            ? referenceLabel(
                evaluateContext.row,
                "projectTitle",
                "project",
                "grantOpportunityTitle",
                "grantOpportunity"
              )
            : undefined
        }
        onClose={closeEvaluate}
        size="md"
        busy={evaluating}
        footer={
          <>
            <button type="button" className="button button-secondary" onClick={closeEvaluate} disabled={evaluating}>
              Cancel
            </button>
            <button type="submit" form="grant-evaluation-form" className="button button-primary" disabled={evaluating}>
              {evaluating ? <span className="button-spinner" aria-hidden="true" /> : null}
              {evaluating ? "Submitting" : "Submit evaluation"}
            </button>
          </>
        }
      >
        <form id="grant-evaluation-form" className="entity-form" onSubmit={handleEvaluate}>
          {evaluateError ? (
            <div className="form-alert" role="alert">
              {evaluateError}
            </div>
          ) : null}
          <FormField
            label="Evaluation score"
            name="score"
            type="number"
            value={score}
            onChange={(value) => setScore(String(value))}
            min={0}
            max={100}
            required
            help="Enter a score between 0 and 100."
          />
          <FormField
            label="Evaluation comments"
            name="comments"
            type="textarea"
            value={comments}
            onChange={(value) => setComments(String(value))}
            placeholder="Assessment, strengths, concerns, and recommendation"
          />
        </form>
      </Modal>
    </>
  );
}
