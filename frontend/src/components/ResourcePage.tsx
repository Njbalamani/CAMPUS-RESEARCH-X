import { useCallback, useEffect, useId, useState } from "react";
import type { FormEvent, ReactNode } from "react";
import type {
  EntityRow,
  FilterConfig,
  FormFieldConfig,
  LookupConfig,
  PageData,
  SelectOption,
  TableColumn
} from "../types";
import { getErrorMessage } from "../services/api";
import {
  createResource,
  deleteResource,
  listResource,
  loadLookupOptions,
  updateResource
} from "../services/resources";
import { getValue, rowLabel } from "../utils/data";
import { useToast } from "../context/ToastContext";
import { DataTable } from "./DataTable";
import { ExportButton } from "./ExportButton";
import { FormField } from "./FormField";
import { Icon } from "./Icon";
import { Modal } from "./Modal";
import { PageHeader } from "./PageHeader";

type FormValues = Record<string, string | boolean>;

interface ResourcePageProps<T extends EntityRow> {
  title: string;
  description: string;
  eyebrow?: string;
  endpoint: string;
  singular: string;
  columns: TableColumn<T>[];
  fields: FormFieldConfig[];
  searchPlaceholder?: string;
  filters?: FilterConfig[];
  defaultValues?: Record<string, string | number | boolean>;
  createLabel?: string;
  emptyMessage?: string;
  rowActions?: (row: T, refresh: () => void) => ReactNode;
  canCreate?: boolean;
  canEdit?: boolean;
  canDelete?: boolean;
  getDeleteLabel?: (row: T) => string;
  beforeTable?: ReactNode;
  exportPath?: string;
  exportLabel?: string;
}

const emptyPage: PageData<EntityRow> = {
  content: [],
  page: 0,
  totalElements: 0,
  totalPages: 0,
  size: 10
};

function buildFormValues<T extends EntityRow>(
  row: T | null,
  fields: FormFieldConfig[],
  defaults?: Record<string, string | number | boolean>
): FormValues {
  const values: FormValues = {};
  fields.forEach((field) => {
    let value: unknown = row ? getValue(row, field.name) : defaults?.[field.name] ?? field.defaultValue ?? "";
    if (value === null || value === undefined) {
      value = "";
    }
    if (typeof value === "object") {
      const record = value as Record<string, unknown>;
      value = record.id ?? "";
    }
    if (field.type === "checkbox") {
      values[field.name] = Boolean(value);
      return;
    }
    let text = typeof value === "boolean" ? String(value) : String(value);
    if (field.type === "date" && text.length >= 10) {
      text = text.slice(0, 10);
    }
    if (field.type === "datetime-local" && text.length >= 16) {
      text = text.slice(0, 16);
    }
    values[field.name] = text;
  });
  return values;
}

export function ResourcePage<T extends EntityRow>({
  title,
  description,
  eyebrow = "CAMPUSRESEARCHX",
  endpoint,
  singular,
  columns,
  fields,
  searchPlaceholder = "Search records",
  filters = [],
  defaultValues,
  createLabel,
  emptyMessage,
  rowActions,
  canCreate = true,
  canEdit = true,
  canDelete = true,
  getDeleteLabel,
  beforeTable,
  exportPath,
  exportLabel
}: ResourcePageProps<T>) {
  const toast = useToast();
  const formId = useId();
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [searchInput, setSearchInput] = useState("");
  const [search, setSearch] = useState("");
  const [filterValues, setFilterValues] = useState<Record<string, string>>(() =>
    Object.fromEntries(filters.map((filter) => [filter.name, ""]))
  );
  const [data, setData] = useState<PageData<T>>({
    ...emptyPage,
    content: []
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [refreshToken, setRefreshToken] = useState(0);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<T | null>(null);
  const [formValues, setFormValues] = useState<FormValues>(() => buildFormValues<T>(null, fields, defaultValues));
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<T | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [lookupOptionsMap, setLookupOptionsMap] = useState<Record<string, SelectOption[]>>({});
  const [lookupError, setLookupError] = useState<string | null>(null);

  const lookupFields = fields.filter(
    (field): field is FormFieldConfig & { lookup: LookupConfig } => field.lookup !== undefined
  );
  const lookupSignature = lookupFields
    .map((field) => `${field.name}:${field.lookup.endpoint}:${field.lookup.labelKey}:${field.lookup.valueKey ?? "id"}`)
    .join("|");

  const refresh = useCallback(() => {
    setRefreshToken((current) => current + 1);
  }, []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    listResource<T>(endpoint, {
      page,
      size,
      search,
      filters: filterValues
    })
      .then((result) => {
        if (!active) {
          return;
        }
        setData(result);
        if (page > 0 && result.content.length === 0 && result.totalPages > 0 && page >= result.totalPages) {
          setPage(result.totalPages - 1);
        }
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
  }, [endpoint, page, size, search, filterValues, refreshToken]);

  useEffect(() => {
    if (lookupFields.length === 0) {
      setLookupOptionsMap({});
      return;
    }
    let active = true;
    setLookupError(null);
    Promise.all(
      lookupFields.map(async (field) => ({
        name: field.name,
        options: await loadLookupOptions(
          field.lookup.endpoint,
          field.lookup.labelKey,
          field.lookup.valueKey ?? "id"
        )
      }))
    )
      .then((results) => {
        if (!active) {
          return;
        }
        const next: Record<string, SelectOption[]> = {};
        results.forEach((result) => {
          next[result.name] = result.options;
        });
        setLookupOptionsMap(next);
      })
      .catch((requestError: unknown) => {
        if (active) {
          setLookupError(getErrorMessage(requestError));
        }
      });
    return () => {
      active = false;
    };
  }, [lookupSignature]);

  const openCreate = () => {
    setEditing(null);
    setFormValues(buildFormValues<T>(null, fields, defaultValues));
    setFormError(null);
    setFormOpen(true);
  };

  const openEdit = (row: T) => {
    setEditing(row);
    setFormValues(buildFormValues<T>(row, fields, defaultValues));
    setFormError(null);
    setFormOpen(true);
  };

  const closeForm = () => {
    if (submitting) {
      return;
    }
    setFormOpen(false);
    setEditing(null);
    setFormError(null);
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setSubmitting(true);
    setFormError(null);
    const payload: Record<string, unknown> = {};
    const isEditing = editing !== null;
    fields.forEach((field) => {
      const raw = formValues[field.name];
      if (field.type === "checkbox") {
        payload[field.name] = Boolean(raw);
        return;
      }
      const text = typeof raw === "boolean" ? String(raw) : raw ?? "";
      if (text === "") {
        if (isEditing && !field.required) {
          payload[field.name] = null;
        }
        return;
      }
      if (field.type === "number" || field.numeric) {
        const numeric = Number(text);
        payload[field.name] = Number.isFinite(numeric) ? numeric : text;
      } else {
        payload[field.name] = text;
      }
    });
    try {
      if (editing?.id !== undefined) {
        await updateResource<T>(endpoint, editing.id, payload);
        toast.success(`${singular} updated successfully.`);
      } else {
        await createResource<T>(endpoint, payload);
        toast.success(`${singular} created successfully.`);
      }
      setFormOpen(false);
      setEditing(null);
      refresh();
    } catch (requestError: unknown) {
      const message = getErrorMessage(requestError);
      setFormError(message);
      toast.error(message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget?.id) {
      return;
    }
    setDeleting(true);
    try {
      await deleteResource(endpoint, deleteTarget.id);
      toast.success(`${singular} deleted successfully.`);
      setDeleteTarget(null);
      if (data.content.length === 1 && page > 0) {
        setPage(page - 1);
      } else {
        refresh();
      }
    } catch (requestError: unknown) {
      toast.error(getErrorMessage(requestError));
    } finally {
      setDeleting(false);
    }
  };

  const deleteLabel = deleteTarget ? (getDeleteLabel ? getDeleteLabel(deleteTarget) : rowLabel(deleteTarget)) : "";

  const renderActions = (row: T) => (
    <div className="row-actions">
      {rowActions ? rowActions(row, refresh) : null}
      {canEdit ? (
        <button
          type="button"
          className="icon-button icon-button-sm"
          onClick={() => openEdit(row)}
          aria-label={`Edit ${rowLabel(row)}`}
          title="Edit"
        >
          <Icon name="edit" size={15} />
        </button>
      ) : null}
      {canDelete ? (
        <button
          type="button"
          className="icon-button icon-button-sm icon-button-danger"
          onClick={() => setDeleteTarget(row)}
          aria-label={`Delete ${rowLabel(row)}`}
          title="Delete"
        >
          <Icon name="trash" size={15} />
        </button>
      ) : null}
    </div>
  );

  const hasActiveFilters =
    search.length > 0 || Object.values(filterValues).some((value) => value !== "");
  const exportFilename = `${endpoint.replace(/^\/+/, "").replace(/\//g, "-")}.csv`;

  return (
    <div className="page">
      <PageHeader
        title={title}
        description={description}
        eyebrow={eyebrow}
        actions={
          exportPath || canCreate ? (
            <>
              {exportPath ? (
                <ExportButton path={exportPath} filename={exportFilename} label={exportLabel ?? "Export CSV"} />
              ) : null}
              {canCreate ? (
                <button type="button" className="button button-primary" onClick={openCreate}>
                  <Icon name="plus" size={16} />
                  {createLabel ?? `New ${singular.toLowerCase()}`}
                </button>
              ) : null}
            </>
          ) : undefined
        }
      />
      {beforeTable}
      <section className="card table-card">
        <div className="table-toolbar">
          <form
            className="toolbar-search"
            role="search"
            onSubmit={(event) => {
              event.preventDefault();
              setPage(0);
              setSearch(searchInput.trim());
            }}
          >
            <label className="sr-only" htmlFor={`${formId}-search`}>
              Search {singular.toLowerCase()} records
            </label>
            <div className="search-control">
              <Icon name="search" size={16} />
              <input
                id={`${formId}-search`}
                type="search"
                value={searchInput}
                onChange={(event) => setSearchInput(event.target.value)}
                placeholder={searchPlaceholder}
              />
            </div>
            <button type="submit" className="button button-secondary button-small">
              Search
            </button>
          </form>
          <div className="toolbar-filters">
            {filters.map((filter) => (
              <div className="filter-control" key={filter.name}>
                <label className="sr-only" htmlFor={`${formId}-${filter.name}`}>
                  {filter.label}
                </label>
                <select
                  id={`${formId}-${filter.name}`}
                  value={filterValues[filter.name] ?? ""}
                  onChange={(event) => {
                    const value = event.target.value;
                    setFilterValues((current) => ({ ...current, [filter.name]: value }));
                    setPage(0);
                  }}
                >
                  <option value="">{filter.label}</option>
                  {filter.options.map((option) => (
                    <option key={option.value} value={option.value}>
                      {option.label}
                    </option>
                  ))}
                </select>
              </div>
            ))}
            {hasActiveFilters ? (
              <button
                type="button"
                className="button button-ghost button-small"
                onClick={() => {
                  setSearch("");
                  setSearchInput("");
                  setFilterValues(Object.fromEntries(filters.map((filter) => [filter.name, ""])));
                  setPage(0);
                }}
              >
                Clear
              </button>
            ) : null}
            <div className="filter-control">
              <label className="sr-only" htmlFor={`${formId}-size`}>
                Rows per page
              </label>
              <select
                id={`${formId}-size`}
                value={size}
                onChange={(event) => {
                  setSize(Number(event.target.value));
                  setPage(0);
                }}
              >
                <option value={10}>10 rows</option>
                <option value={25}>25 rows</option>
                <option value={50}>50 rows</option>
              </select>
            </div>
          </div>
        </div>
        <DataTable<T>
          columns={columns}
          rows={data.content}
          loading={loading}
          error={error}
          onRetry={refresh}
          actions={renderActions}
          page={page}
          size={size}
          totalPages={data.totalPages}
          totalElements={data.totalElements}
          onPageChange={setPage}
          emptyMessage={emptyMessage ?? `No ${singular.toLowerCase()} records found.`}
          tableLabel={`${singular} records`}
        />
      </section>

      <Modal
        open={formOpen}
        title={editing ? `Edit ${singular.toLowerCase()}` : `New ${singular.toLowerCase()}`}
        description={editing ? `Update the details for this ${singular.toLowerCase()}.` : `Add a new ${singular.toLowerCase()} to the platform.`}
        onClose={closeForm}
        size="lg"
        busy={submitting}
        footer={
          <>
            <button type="button" className="button button-secondary" onClick={closeForm} disabled={submitting}>
              Cancel
            </button>
            <button type="submit" form={formId} className="button button-primary" disabled={submitting}>
              {submitting ? <span className="button-spinner" aria-hidden="true" /> : null}
              {submitting ? "Saving" : editing ? "Save changes" : `Create ${singular.toLowerCase()}`}
            </button>
          </>
        }
      >
        <form id={formId} className="entity-form" onSubmit={handleSubmit} noValidate={false}>
          {formError ? (
            <div className="form-alert" role="alert">
              <Icon name="warning" size={17} />
              <span>{formError}</span>
            </div>
          ) : null}
          {lookupError ? (
            <div className="form-alert" role="alert">
              <Icon name="warning" size={17} />
              <span>Related records could not be loaded: {lookupError}</span>
            </div>
          ) : null}
          <div className="form-grid">
            {fields.map((field) => {
              const current = formValues[field.name] ?? "";
              return (
                <div key={field.name} className={field.colSpan === 2 ? "form-col-span-2" : undefined}>
                  <FormField
                    label={field.label}
                    name={field.name}
                    type={field.type}
                    value={current}
                    onChange={(value) =>
                      setFormValues((values) => ({
                        ...values,
                        [field.name]: value
                      }))
                    }
                    options={field.options ?? lookupOptionsMap[field.name] ?? []}
                    required={field.required}
                    placeholder={field.placeholder}
                    help={field.help}
                    min={field.min}
                    max={field.max}
                    step={field.step}
                    disabled={field.disabled}
                  />
                </div>
              );
            })}
          </div>
        </form>
      </Modal>

      <Modal
        open={deleteTarget !== null}
        title={`Delete ${singular.toLowerCase()}`}
        description="This action cannot be undone."
        onClose={() => {
          if (!deleting) {
            setDeleteTarget(null);
          }
        }}
        size="sm"
        busy={deleting}
        footer={
          <>
            <button
              type="button"
              className="button button-secondary"
              onClick={() => setDeleteTarget(null)}
              disabled={deleting}
            >
              Cancel
            </button>
            <button type="button" className="button button-danger" onClick={handleDelete} disabled={deleting}>
              {deleting ? <span className="button-spinner" aria-hidden="true" /> : <Icon name="trash" size={15} />}
              {deleting ? "Deleting" : "Delete"}
            </button>
          </>
        }
      >
        <p className="confirm-text">
          Are you sure you want to delete <strong>{deleteLabel}</strong>?
        </p>
      </Modal>
    </div>
  );
}
