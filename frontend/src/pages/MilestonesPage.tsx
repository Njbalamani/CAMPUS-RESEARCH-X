import { useState } from "react";
import type { FormEvent } from "react";
import type { FilterConfig, FormFieldConfig, Milestone, TableColumn } from "../types";
import { ResourcePage } from "../components/ResourcePage";
import { StatusBadge } from "../components/Badge";
import { WorkflowButton } from "../components/WorkflowButton";
import { FormField } from "../components/FormField";
import { Modal } from "../components/Modal";
import { useToast } from "../context/ToastContext";
import { getErrorMessage } from "../services/api";
import { runWorkflow } from "../services/resources";
import { normalizeStatus, referenceLabel } from "../utils/data";
import { formatDate } from "../utils/format";

const statuses = [
  { label: "Pending", value: "PENDING" },
  { label: "In progress", value: "IN_PROGRESS" },
  { label: "Submitted", value: "SUBMITTED" },
  { label: "Under review", value: "UNDER_REVIEW" },
  { label: "Approved", value: "APPROVED" },
  { label: "Completed", value: "COMPLETED" },
  { label: "Overdue", value: "OVERDUE" }
];

const columns: TableColumn<Milestone>[] = [
  {
    key: "title",
    header: "Milestone",
    render: (row) => (
      <div className="cell-stack">
        <strong>{String(row.title ?? "Untitled milestone")}</strong>
        <span>{referenceLabel(row, "projectTitle", "project")}</span>
      </div>
    )
  },
  {
    key: "dueDate",
    header: "Due date",
    render: (row) => formatDate(row.dueDate)
  },
  {
    key: "completionDate",
    header: "Completed",
    render: (row) => formatDate(row.completionDate)
  },
  {
    key: "progress",
    header: "Progress",
    render: (row) => `${Number(row.progress ?? 0)}%`
  },
  { key: "status", header: "Status", render: (row) => <StatusBadge status={row.status} /> }
];

const fields: FormFieldConfig[] = [
  {
    name: "projectId",
    label: "Project",
    type: "select",
    required: true,
    numeric: true,
    lookup: { endpoint: "/projects", labelKey: "title" },
    placeholder: "Select a project"
  },
  { name: "title", label: "Milestone title", required: true, placeholder: "Milestone title" },
  { name: "dueDate", label: "Due date", type: "date", required: true },
  { name: "completionDate", label: "Completion date", type: "date" },
  { name: "progress", label: "Progress (%)", type: "number", min: 0, max: 100 },
  {
    name: "status",
    label: "Status",
    type: "select",
    required: true,
    defaultValue: "PENDING",
    options: statuses
  },
  {
    name: "description",
    label: "Description",
    type: "textarea",
    colSpan: 2,
    placeholder: "Deliverables and acceptance criteria"
  }
];

const filters: FilterConfig[] = [
  {
    name: "status",
    label: "All statuses",
    options: statuses
  }
];

interface ReviewContext {
  row: Milestone;
  refresh: () => void;
}

export default function MilestonesPage() {
  const toast = useToast();
  const [reviewContext, setReviewContext] = useState<ReviewContext | null>(null);
  const [decision, setDecision] = useState("APPROVED");
  const [comments, setComments] = useState("");
  const [reviewError, setReviewError] = useState<string | null>(null);
  const [reviewing, setReviewing] = useState(false);

  const submitMilestone = async (row: Milestone, refresh: () => void) => {
    if (row.id === undefined) {
      return;
    }
    try {
      await runWorkflow(`/milestones/${row.id}/submit`);
      toast.success("Milestone submitted for review.");
      refresh();
    } catch (error: unknown) {
      toast.error(getErrorMessage(error));
    }
  };

  const openReview = (row: Milestone, refresh: () => void) => {
    setReviewContext({ row, refresh });
    setDecision("APPROVED");
    setComments(String(row.reviewComments ?? ""));
    setReviewError(null);
  };

  const closeReview = () => {
    if (reviewing) {
      return;
    }
    setReviewContext(null);
    setReviewError(null);
  };

  const handleReview = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!reviewContext?.row.id) {
      return;
    }
    setReviewing(true);
    setReviewError(null);
    try {
      await runWorkflow(`/milestones/${reviewContext.row.id}/review`, {
        decision,
        comments: comments.trim()
      });
      toast.success("Milestone review recorded.");
      reviewContext.refresh();
      setReviewContext(null);
    } catch (error: unknown) {
      const message = getErrorMessage(error);
      setReviewError(message);
      toast.error(message);
    } finally {
      setReviewing(false);
    }
  };

  return (
    <>
      <ResourcePage<Milestone>
        title="Milestones"
        description="Structure project delivery with milestone submissions and formal review."
        eyebrow="Research"
        endpoint="/milestones"
        singular="Milestone"
        columns={columns}
        fields={fields}
        filters={filters}
        searchPlaceholder="Search milestones by title or project"
        createLabel="New milestone"
        rowActions={(row, refresh) => {
          const status = normalizeStatus(row.status);
          return (
            <>
              {["", "PENDING", "DRAFT", "NEW", "IN_PROGRESS"].includes(status) ? (
                <WorkflowButton
                  label="Submit"
                  icon="upload"
                  onRun={() => submitMilestone(row, refresh)}
                />
              ) : null}
              {["SUBMITTED", "UNDER_REVIEW", "IN_REVIEW"].includes(status) ? (
                <button
                  type="button"
                  className="button button-primary button-small"
                  onClick={() => openReview(row, refresh)}
                >
                  Review
                </button>
              ) : null}
            </>
          );
        }}
      />
      <Modal
        open={reviewContext !== null}
        title="Review milestone"
        description={reviewContext ? String(reviewContext.row.title ?? "") : undefined}
        onClose={closeReview}
        size="md"
        busy={reviewing}
        footer={
          <>
            <button type="button" className="button button-secondary" onClick={closeReview} disabled={reviewing}>
              Cancel
            </button>
            <button type="submit" form="milestone-review-form" className="button button-primary" disabled={reviewing}>
              {reviewing ? <span className="button-spinner" aria-hidden="true" /> : null}
              {reviewing ? "Submitting" : "Submit review"}
            </button>
          </>
        }
      >
        <form id="milestone-review-form" className="entity-form" onSubmit={handleReview}>
          {reviewError ? (
            <div className="form-alert" role="alert">
              {reviewError}
            </div>
          ) : null}
          <FormField
            label="Review decision"
            name="decision"
            type="select"
            value={decision}
            onChange={(value) => setDecision(String(value))}
            required
            options={[
              { label: "Approve", value: "APPROVED" },
              { label: "Request revision", value: "REVISION_REQUIRED" },
              { label: "Reject", value: "REJECTED" }
            ]}
          />
          <FormField
            label="Review comments"
            name="reviewComments"
            type="textarea"
            value={comments}
            onChange={(value) => setComments(String(value))}
            placeholder="Findings and feedback for the project team"
          />
        </form>
      </Modal>
    </>
  );
}
