import { useState } from "react";
import type { FormEvent } from "react";
import type { Budget, FilterConfig, FormFieldConfig, TableColumn } from "../types";
import { ResourcePage } from "../components/ResourcePage";
import { StatusBadge } from "../components/Badge";
import { FormField } from "../components/FormField";
import { Modal } from "../components/Modal";
import { useToast } from "../context/ToastContext";
import { getErrorMessage } from "../services/api";
import { runWorkflow } from "../services/resources";
import { referenceLabel } from "../utils/data";
import { formatCurrency, formatPercent } from "../utils/format";

const statuses = [
  { label: "Draft", value: "DRAFT" },
  { label: "Approved", value: "APPROVED" },
  { label: "Active", value: "ACTIVE" },
  { label: "Closed", value: "CLOSED" },
  { label: "Exceeded", value: "EXCEEDED" }
];

const columns: TableColumn<Budget>[] = [
  {
    key: "project",
    header: "Project",
    render: (row) => (
      <div className="cell-stack">
        <strong>{referenceLabel(row, "projectTitle", "project")}</strong>
        <span>{String(row.fiscalYear ?? "Current fiscal year")}</span>
      </div>
    )
  },
  {
    key: "totalAmount",
    header: "Total budget",
    render: (row) => formatCurrency(row.totalAmount)
  },
  {
    key: "allocatedAmount",
    header: "Allocated",
    render: (row) => formatCurrency(row.allocatedAmount)
  },
  {
    key: "spentAmount",
    header: "Spent",
    render: (row) => formatCurrency(row.spentAmount ?? row.disbursedAmount)
  },
  {
    key: "utilization",
    header: "Utilization",
    render: (row) => {
      const total = Number(row.totalAmount ?? 0);
      const spent = Number(row.spentAmount ?? row.disbursedAmount ?? 0);
      const utilization = Number(row.utilizationPercentage ?? (total > 0 ? (spent / total) * 100 : 0));
      return formatPercent(utilization);
    }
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
  {
    name: "fiscalYear",
    label: "Fiscal year",
    required: true,
    defaultValue: String(new Date().getFullYear())
  },
  { name: "totalAmount", label: "Total budget", type: "number", min: 0, step: 1000, required: true },
  { name: "allocatedAmount", label: "Allocated amount", type: "number", min: 0, step: 1000 },
  { name: "disbursedAmount", label: "Disbursed amount", type: "number", min: 0, step: 1000 },
  {
    name: "status",
    label: "Status",
    type: "select",
    required: true,
    defaultValue: "DRAFT",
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

type TransactionType = "allocations" | "disbursements" | "expenses";

interface TransactionContext {
  row: Budget;
  refresh: () => void;
  type: TransactionType;
}

const transactionLabels: Record<TransactionType, string> = {
  allocations: "Allocation",
  disbursements: "Disbursement",
  expenses: "Expense"
};

export default function BudgetsPage() {
  const toast = useToast();
  const [transactionContext, setTransactionContext] = useState<TransactionContext | null>(null);
  const [amount, setAmount] = useState("");
  const [description, setDescription] = useState("");
  const [transactionDate, setTransactionDate] = useState("");
  const [reference, setReference] = useState("");
  const [transactionError, setTransactionError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const openTransaction = (row: Budget, refresh: () => void, type: TransactionType) => {
    setTransactionContext({ row, refresh, type });
    setAmount("");
    setDescription("");
    setReference("");
    setTransactionDate(new Date().toISOString().slice(0, 10));
    setTransactionError(null);
  };

  const closeTransaction = () => {
    if (submitting) {
      return;
    }
    setTransactionContext(null);
    setTransactionError(null);
  };

  const handleTransaction = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!transactionContext?.row.id) {
      return;
    }
    setSubmitting(true);
    setTransactionError(null);
    try {
      await runWorkflow(`/budgets/${transactionContext.row.id}/${transactionContext.type}`, {
        amount: Number(amount),
        description: description.trim(),
        date: transactionDate,
        transactionDate,
        reference: reference.trim()
      });
      toast.success(`${transactionLabels[transactionContext.type]} recorded successfully.`);
      transactionContext.refresh();
      setTransactionContext(null);
    } catch (error: unknown) {
      const message = getErrorMessage(error);
      setTransactionError(message);
      toast.error(message);
    } finally {
      setSubmitting(false);
    }
  };

  const activeLabel = transactionContext ? transactionLabels[transactionContext.type] : "Transaction";

  return (
    <>
      <ResourcePage<Budget>
        title="Budgets"
        description="Manage project budgets, allocations, disbursements, and expenditure."
        eyebrow="Funding"
        endpoint="/budgets"
        singular="Budget"
        columns={columns}
        fields={fields}
        filters={filters}
        searchPlaceholder="Search budgets by project or fiscal year"
        createLabel="New budget"
        rowActions={(row, refresh) => (
          <>
            <button
              type="button"
              className="button button-ghost button-small"
              onClick={() => openTransaction(row, refresh, "allocations")}
            >
              Allocate
            </button>
            <button
              type="button"
              className="button button-ghost button-small"
              onClick={() => openTransaction(row, refresh, "disbursements")}
            >
              Disburse
            </button>
            <button
              type="button"
              className="button button-ghost button-small"
              onClick={() => openTransaction(row, refresh, "expenses")}
            >
              Expense
            </button>
          </>
        )}
      />
      <Modal
        open={transactionContext !== null}
        title={`Record ${activeLabel.toLowerCase()}`}
        description={
          transactionContext
            ? referenceLabel(
                transactionContext.row,
                "projectTitle",
                "project",
                "id"
              )
            : undefined
        }
        onClose={closeTransaction}
        size="md"
        busy={submitting}
        footer={
          <>
            <button type="button" className="button button-secondary" onClick={closeTransaction} disabled={submitting}>
              Cancel
            </button>
            <button type="submit" form="budget-transaction-form" className="button button-primary" disabled={submitting}>
              {submitting ? <span className="button-spinner" aria-hidden="true" /> : null}
              {submitting ? "Saving" : `Record ${activeLabel.toLowerCase()}`}
            </button>
          </>
        }
      >
        <form id="budget-transaction-form" className="entity-form" onSubmit={handleTransaction}>
          {transactionError ? (
            <div className="form-alert" role="alert">
              {transactionError}
            </div>
          ) : null}
          <div className="form-grid">
            <FormField
              label="Amount"
              name="amount"
              type="number"
              value={amount}
              onChange={(value) => setAmount(String(value))}
              min={0}
              step={100}
              required
            />
            <FormField
              label="Date"
              name="transactionDate"
              type="date"
              value={transactionDate}
              onChange={(value) => setTransactionDate(String(value))}
              required
            />
            <div className="form-col-span-2">
              <FormField
                label="Reference"
                name="reference"
                value={reference}
                onChange={(value) => setReference(String(value))}
                placeholder="Purchase order, voucher, or internal reference"
              />
            </div>
            <div className="form-col-span-2">
              <FormField
                label="Description"
                name="description"
                type="textarea"
                value={description}
                onChange={(value) => setDescription(String(value))}
                placeholder="Purpose and details for this transaction"
                required
              />
            </div>
          </div>
        </form>
      </Modal>
    </>
  );
}
