import { useCallback, useEffect, useState } from "react";
import type { FormEvent } from "react";
import type { Budget, BudgetUtilizationDatum } from "../types";
import { ExportButton } from "../components/ExportButton";
import { FormField } from "../components/FormField";
import { Icon } from "../components/Icon";
import { PageHeader } from "../components/PageHeader";
import { InlineError } from "../components/States";
import { useToast } from "../context/ToastContext";
import { api, getErrorMessage } from "../services/api";
import { listAll, runWorkflow } from "../services/resources";
import { referenceLabel, toList } from "../utils/data";
import { formatCurrency, formatPercent } from "../utils/format";

type TransactionType = "disbursements" | "expenses";

interface ApprovalTarget {
  type: "disbursements" | "expenses";
  id: string;
}

export default function FundingPage() {
  const toast = useToast();
  const [budgets, setBudgets] = useState<Budget[]>([]);
  const [utilization, setUtilization] = useState<BudgetUtilizationDatum[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [refreshToken, setRefreshToken] = useState(0);
  const [transactionType, setTransactionType] = useState<TransactionType>("disbursements");
  const [budgetId, setBudgetId] = useState("");
  const [amount, setAmount] = useState("");
  const [description, setDescription] = useState("");
  const [transactionDate, setTransactionDate] = useState(new Date().toISOString().slice(0, 10));
  const [reference, setReference] = useState("");
  const [transactionError, setTransactionError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [approvalTarget, setApprovalTarget] = useState<ApprovalTarget>({ type: "disbursements", id: "" });
  const [approving, setApproving] = useState(false);

  const refresh = useCallback(() => setRefreshToken((current) => current + 1), []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    Promise.all([
      listAll<Budget>("/budgets"),
      api.get<unknown>("/analytics/budget-utilization")
    ])
      .then(([budgetRows, utilizationPayload]) => {
        if (!active) {
          return;
        }
        setBudgets(budgetRows);
        setUtilization(toList<BudgetUtilizationDatum>(utilizationPayload));
      })
      .catch((requestError: unknown) => {
        if (active) {
          setError(getErrorMessage(requestError));
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });
    return () => {
      active = false;
    };
  }, [refreshToken]);

  const utilizationRows: BudgetUtilizationDatum[] =
    utilization.length > 0
      ? utilization
      : budgets.map((budget) => {
          const total = Number(budget.totalAmount ?? 0);
          const spent = Number(budget.spentAmount ?? budget.disbursedAmount ?? 0);
          return {
            id: budget.id,
            project: referenceLabel(budget, "projectTitle", "project", "id"),
            utilizationPercentage: Number(
              budget.utilizationPercentage ?? (total > 0 ? (spent / total) * 100 : 0)
            ),
            totalBudget: budget.totalAmount,
            spentAmount: budget.spentAmount ?? budget.disbursedAmount,
            allocatedAmount: budget.allocatedAmount
          };
        });

  const budgetOptions = budgets
    .filter((budget) => budget.id !== undefined)
    .map((budget) => ({
      value: String(budget.id),
      label: `${referenceLabel(budget, "projectTitle", "project", "id")} · ${String(
        budget.fiscalYear ?? "Current year"
      )}`
    }));

  const handleTransaction = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!budgetId) {
      setTransactionError("Select a budget account.");
      return;
    }
    setSubmitting(true);
    setTransactionError(null);
    try {
      await runWorkflow(`/budgets/${budgetId}/${transactionType}`, {
        amount: Number(amount),
        description: description.trim(),
        date: transactionDate,
        transactionDate,
        reference: reference.trim()
      });
      toast.success(`${transactionType === "disbursements" ? "Disbursement" : "Expense"} recorded.`);
      setAmount("");
      setDescription("");
      setReference("");
      refresh();
    } catch (requestError: unknown) {
      const message = getErrorMessage(requestError);
      setTransactionError(message);
      toast.error(message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleApprove = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!approvalTarget.id) {
      return;
    }
    setApproving(true);
    try {
      await runWorkflow(`/funding/${approvalTarget.type}/${approvalTarget.id}/approve`);
      toast.success(`${approvalTarget.type === "disbursements" ? "Disbursement" : "Expense"} approved.`);
      setApprovalTarget((current) => ({ ...current, id: "" }));
      refresh();
    } catch (requestError: unknown) {
      toast.error(getErrorMessage(requestError));
    } finally {
      setApproving(false);
    }
  };

  return (
    <div className="page">
      <PageHeader
        eyebrow="Funding"
        title="Funding control"
        description="Monitor budget consumption, record financial transactions, and approve pending funding items."
        actions={
          <>
            <ExportButton path="/funding/export" filename="funding-report.csv" label="Export CSV" />
            <button type="button" className="button button-secondary" onClick={refresh} disabled={loading}>
              <Icon name="refresh" size={16} />
              Refresh
            </button>
          </>
        }
      />
      {error ? <InlineError message={error} onRetry={refresh} /> : null}
      <div className="funding-grid">
        <section className="card funding-table-card">
          <header className="chart-card-header">
            <div>
              <h2 className="card-title">Budget utilization</h2>
              <p className="card-description">Spend against approved budgets across the research portfolio.</p>
            </div>
            <span className="count-chip">{utilizationRows.length} budgets</span>
          </header>
          {loading ? (
            <div className="funding-loading">
              <span className="skeleton skeleton-line" />
              <span className="skeleton skeleton-line" />
              <span className="skeleton skeleton-line" />
            </div>
          ) : utilizationRows.length === 0 ? (
            <p className="table-empty">No budget utilization data is available.</p>
          ) : (
            <div className="table-wrapper">
              <table aria-label="Budget utilization">
                <thead>
                  <tr>
                    <th scope="col">Project</th>
                    <th scope="col">Utilization</th>
                    <th scope="col">Total budget</th>
                    <th scope="col">Spent</th>
                  </tr>
                </thead>
                <tbody>
                  {utilizationRows.map((item, index) => {
                    const percentage = Math.min(100, Math.max(0, Number(item.utilizationPercentage) || 0));
                    return (
                      <tr key={`${item.project}-${index}`}>
                        <td>
                          <strong>{item.project}</strong>
                        </td>
                        <td>
                          <div className="utilization-cell">
                            <div className="progress-track">
                              <span
                                className={`progress-fill ${
                                  percentage >= 90 ? "is-critical" : percentage >= 70 ? "is-warning" : ""
                                }`}
                                style={{ width: `${percentage}%` }}
                              />
                            </div>
                            <span>{formatPercent(percentage)}</span>
                          </div>
                        </td>
                        <td>{item.totalBudget !== undefined ? formatCurrency(item.totalBudget) : "—"}</td>
                        <td>{item.spentAmount !== undefined ? formatCurrency(item.spentAmount) : "—"}</td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </section>

        <div className="funding-side">
          <section className="card side-card">
            <div className="side-card-header">
              <span className="side-icon">
                <Icon name="wallet" size={18} />
              </span>
              <div>
                <h2 className="card-title">Record transaction</h2>
                <p className="card-description">Post a disbursement or expense to a budget.</p>
              </div>
            </div>
            <div className="segmented" role="group" aria-label="Transaction type">
              <button
                type="button"
                className={transactionType === "disbursements" ? "is-active" : ""}
                onClick={() => setTransactionType("disbursements")}
              >
                Disbursement
              </button>
              <button
                type="button"
                className={transactionType === "expenses" ? "is-active" : ""}
                onClick={() => setTransactionType("expenses")}
              >
                Expense
              </button>
            </div>
            <form className="stack-form" onSubmit={handleTransaction}>
              {transactionError ? (
                <div className="form-alert" role="alert">
                  {transactionError}
                </div>
              ) : null}
              <FormField
                label="Budget account"
                name="funding-budget"
                type="select"
                value={budgetId}
                onChange={(value) => setBudgetId(String(value))}
                options={budgetOptions}
                required
                placeholder="Select a budget"
              />
              <FormField
                label="Amount"
                name="funding-amount"
                type="number"
                value={amount}
                onChange={(value) => setAmount(String(value))}
                min={0}
                step={100}
                required
              />
              <FormField
                label="Date"
                name="funding-date"
                type="date"
                value={transactionDate}
                onChange={(value) => setTransactionDate(String(value))}
                required
              />
              <FormField
                label="Reference"
                name="funding-reference"
                value={reference}
                onChange={(value) => setReference(String(value))}
                placeholder="Voucher or internal reference"
              />
              <FormField
                label="Description"
                name="funding-description"
                type="textarea"
                value={description}
                onChange={(value) => setDescription(String(value))}
                placeholder="Purpose of the transaction"
                required
              />
              <button type="submit" className="button button-primary button-block" disabled={submitting}>
                {submitting ? <span className="button-spinner" aria-hidden="true" /> : null}
                {submitting
                  ? "Saving"
                  : `Record ${transactionType === "disbursements" ? "disbursement" : "expense"}`}
              </button>
            </form>
          </section>

          <section className="card side-card">
            <div className="side-card-header">
              <span className="side-icon side-icon-amber">
                <Icon name="check" size={18} />
              </span>
              <div>
                <h2 className="card-title">Approve funding item</h2>
                <p className="card-description">Approve a pending disbursement or expense by its record ID.</p>
              </div>
            </div>
            <form className="stack-form" onSubmit={handleApprove}>
              <FormField
                label="Item type"
                name="approval-type"
                type="select"
                value={approvalTarget.type}
                onChange={(value) =>
                  setApprovalTarget({ type: value === "expenses" ? "expenses" : "disbursements", id: approvalTarget.id })
                }
                options={[
                  { label: "Disbursement", value: "disbursements" },
                  { label: "Expense", value: "expenses" }
                ]}
                required
              />
              <FormField
                label="Record ID"
                name="approval-id"
                type="number"
                value={approvalTarget.id}
                onChange={(value) => setApprovalTarget((current) => ({ ...current, id: String(value) }))}
                placeholder="Enter the pending item ID"
                min={1}
                required
              />
              <button type="submit" className="button button-primary button-block" disabled={approving}>
                {approving ? <span className="button-spinner" aria-hidden="true" /> : <Icon name="check" size={16} />}
                {approving ? "Approving" : "Approve item"}
              </button>
            </form>
          </section>
        </div>
      </div>
    </div>
  );
}
