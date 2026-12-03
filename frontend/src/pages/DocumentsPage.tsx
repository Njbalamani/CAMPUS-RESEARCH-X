import { useCallback, useEffect, useId, useState } from "react";
import type { FormEvent } from "react";
import type { DocumentRecord, PageData, TableColumn } from "../types";
import { Badge } from "../components/Badge";
import { DataTable } from "../components/DataTable";
import { FormField } from "../components/FormField";
import { Icon } from "../components/Icon";
import { Modal } from "../components/Modal";
import { PageHeader } from "../components/PageHeader";
import { useToast } from "../context/ToastContext";
import { api, getErrorMessage } from "../services/api";
import { deleteResource, listResource, updateResource } from "../services/resources";
import { formatBytes, formatDateTime } from "../utils/format";

const categories = [
  { label: "Proposal", value: "PROPOSAL" },
  { label: "Grant", value: "GRANT" },
  { label: "Report", value: "REPORT" },
  { label: "Publication", value: "PUBLICATION" },
  { label: "Patent", value: "PATENT" },
  { label: "Policy", value: "POLICY" },
  { label: "Other", value: "OTHER" }
];

const entityTypes = [
  { label: "Project", value: "PROJECT" },
  { label: "Researcher", value: "RESEARCHER" },
  { label: "Department", value: "DEPARTMENT" },
  { label: "Grant application", value: "GRANT_APPLICATION" },
  { label: "Publication", value: "PUBLICATION" },
  { label: "Patent", value: "PATENT" },
  { label: "Innovation", value: "INNOVATION" }
];

const accessLevels = [
  { label: "Public", value: "PUBLIC" },
  { label: "Internal", value: "INTERNAL" },
  { label: "Restricted", value: "RESTRICTED" },
  { label: "Confidential", value: "CONFIDENTIAL" }
];

const columns: TableColumn<DocumentRecord>[] = [
  {
    key: "fileName",
    header: "Document",
    render: (row) => (
      <div className="document-cell">
        <span className="document-icon">
          <Icon name="file" size={17} />
        </span>
        <div className="cell-stack">
          <strong>{String(row.fileName ?? row.title ?? row.name ?? "Untitled document")}</strong>
          <span>{String(row.contentType ?? "File")}</span>
        </div>
      </div>
    )
  },
  {
    key: "category",
    header: "Category",
    render: (row) => <Badge tone="neutral">{String(row.category ?? "—")}</Badge>
  },
  {
    key: "entityType",
    header: "Linked to",
    render: (row) => (
      <div className="cell-stack">
        <span>{String(row.entityType ?? "—")}</span>
        <span>{row.entityId !== undefined ? `ID ${row.entityId}` : ""}</span>
      </div>
    )
  },
  {
    key: "accessLevel",
    header: "Access",
    render: (row) => {
      const level = String(row.accessLevel ?? "");
      const tone = level === "PUBLIC" ? "success" : level === "CONFIDENTIAL" ? "danger" : "warning";
      return <Badge tone={tone}>{level || "—"}</Badge>;
    }
  },
  {
    key: "fileSize",
    header: "Size",
    render: (row) => formatBytes(row.fileSize)
  },
  {
    key: "uploadedAt",
    header: "Uploaded",
    render: (row) => formatDateTime(row.uploadedAt ?? row.createdAt)
  }
];

const emptyPage: PageData<DocumentRecord> = {
  content: [],
  page: 0,
  size: 10,
  totalElements: 0,
  totalPages: 0
};

interface UploadForm {
  category: string;
  entityType: string;
  entityId: string;
  accessLevel: string;
  file: File | null;
}

interface EditForm {
  category: string;
  entityType: string;
  entityId: string;
  accessLevel: string;
}

const initialUpload: UploadForm = {
  category: "REPORT",
  entityType: "PROJECT",
  entityId: "",
  accessLevel: "INTERNAL",
  file: null
};

export default function DocumentsPage() {
  const toast = useToast();
  const fileInputId = useId();
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [searchInput, setSearchInput] = useState("");
  const [search, setSearch] = useState("");
  const [categoryFilter, setCategoryFilter] = useState("");
  const [data, setData] = useState<PageData<DocumentRecord>>(emptyPage);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [refreshToken, setRefreshToken] = useState(0);
  const [uploadOpen, setUploadOpen] = useState(false);
  const [uploadForm, setUploadForm] = useState<UploadForm>(initialUpload);
  const [uploadError, setUploadError] = useState<string | null>(null);
  const [uploading, setUploading] = useState(false);
  const [editTarget, setEditTarget] = useState<DocumentRecord | null>(null);
  const [editForm, setEditForm] = useState<EditForm>({
    category: "REPORT",
    entityType: "PROJECT",
    entityId: "",
    accessLevel: "INTERNAL"
  });
  const [editError, setEditError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<DocumentRecord | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [downloadingId, setDownloadingId] = useState<string | null>(null);

  const refresh = useCallback(() => setRefreshToken((current) => current + 1), []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    listResource<DocumentRecord>("/documents", {
      page,
      size,
      search,
      filters: { category: categoryFilter }
    })
      .then((result) => {
        if (active) {
          setData(result);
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
  }, [page, size, search, categoryFilter, refreshToken]);

  const documentName = (row: DocumentRecord) => String(row.fileName ?? row.title ?? row.name ?? "document");

  const handleUpload = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!uploadForm.file) {
      setUploadError("Select a file to upload.");
      return;
    }
    setUploading(true);
    setUploadError(null);
    const formData = new FormData();
    formData.append("file", uploadForm.file);
    formData.append("category", uploadForm.category);
    formData.append("entityType", uploadForm.entityType);
    formData.append("entityId", uploadForm.entityId);
    formData.append("accessLevel", uploadForm.accessLevel);
    try {
      await api.upload<unknown>("/documents/upload", formData);
      toast.success("Document uploaded successfully.");
      setUploadOpen(false);
      setUploadForm(initialUpload);
      refresh();
    } catch (requestError: unknown) {
      const message = getErrorMessage(requestError);
      setUploadError(message);
      toast.error(message);
    } finally {
      setUploading(false);
    }
  };

  const openEdit = (row: DocumentRecord) => {
    setEditTarget(row);
    setEditForm({
      category: String(row.category ?? "OTHER"),
      entityType: String(row.entityType ?? "PROJECT"),
      entityId: row.entityId !== undefined && row.entityId !== null ? String(row.entityId) : "",
      accessLevel: String(row.accessLevel ?? "INTERNAL")
    });
    setEditError(null);
  };

  const handleEdit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!editTarget?.id) {
      return;
    }
    setSaving(true);
    setEditError(null);
    try {
      await updateResource<unknown>("/documents", editTarget.id, {
        category: editForm.category,
        entityType: editForm.entityType,
        entityId: editForm.entityId === "" ? null : Number(editForm.entityId),
        accessLevel: editForm.accessLevel
      });
      toast.success("Document details updated.");
      setEditTarget(null);
      refresh();
    } catch (requestError: unknown) {
      const message = getErrorMessage(requestError);
      setEditError(message);
      toast.error(message);
    } finally {
      setSaving(false);
    }
  };

  const handleDownload = async (row: DocumentRecord) => {
    if (!row.id) {
      return;
    }
    setDownloadingId(String(row.id));
    try {
      await api.download(`/documents/${row.id}/download`, documentName(row));
      toast.success("Download started.");
    } catch (requestError: unknown) {
      toast.error(getErrorMessage(requestError));
    } finally {
      setDownloadingId(null);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget?.id) {
      return;
    }
    setDeleting(true);
    try {
      await deleteResource("/documents", deleteTarget.id);
      toast.success("Document deleted.");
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

  return (
    <div className="page">
      <PageHeader
        eyebrow="Outputs"
        title="Documents"
        description="Upload, classify, and retrieve institutional research documents with controlled access."
        actions={
          <button type="button" className="button button-primary" onClick={() => setUploadOpen(true)}>
            <Icon name="upload" size={16} />
            Upload document
          </button>
        }
      />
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
            <label className="sr-only" htmlFor="document-search">
              Search documents
            </label>
            <div className="search-control">
              <Icon name="search" size={16} />
              <input
                id="document-search"
                type="search"
                value={searchInput}
                onChange={(event) => setSearchInput(event.target.value)}
                placeholder="Search documents by name or category"
              />
            </div>
            <button type="submit" className="button button-secondary button-small">
              Search
            </button>
          </form>
          <div className="toolbar-filters">
            <div className="filter-control">
              <label className="sr-only" htmlFor="document-category">
                Filter by category
              </label>
              <select
                id="document-category"
                value={categoryFilter}
                onChange={(event) => {
                  setCategoryFilter(event.target.value);
                  setPage(0);
                }}
              >
                <option value="">All categories</option>
                {categories.map((category) => (
                  <option key={category.value} value={category.value}>
                    {category.label}
                  </option>
                ))}
              </select>
            </div>
            <div className="filter-control">
              <label className="sr-only" htmlFor="document-size">
                Rows per page
              </label>
              <select
                id="document-size"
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
        <DataTable<DocumentRecord>
          columns={columns}
          rows={data.content}
          loading={loading}
          error={error}
          onRetry={refresh}
          page={page}
          size={size}
          totalPages={data.totalPages}
          totalElements={data.totalElements}
          onPageChange={setPage}
          tableLabel="Documents"
          emptyMessage="No documents found."
          actions={(row) => (
            <div className="row-actions">
              <button
                type="button"
                className="icon-button icon-button-sm"
                onClick={() => void handleDownload(row)}
                disabled={downloadingId === String(row.id)}
                aria-label={`Download ${documentName(row)}`}
                title="Download"
              >
                {downloadingId === String(row.id) ? (
                  <span className="button-spinner" aria-hidden="true" />
                ) : (
                  <Icon name="download" size={15} />
                )}
              </button>
              <button
                type="button"
                className="icon-button icon-button-sm"
                onClick={() => openEdit(row)}
                aria-label={`Edit ${documentName(row)}`}
                title="Edit"
              >
                <Icon name="edit" size={15} />
              </button>
              <button
                type="button"
                className="icon-button icon-button-sm icon-button-danger"
                onClick={() => setDeleteTarget(row)}
                aria-label={`Delete ${documentName(row)}`}
                title="Delete"
              >
                <Icon name="trash" size={15} />
              </button>
            </div>
          )}
        />
      </section>

      <Modal
        open={uploadOpen}
        title="Upload document"
        description="Attach a file and classify it for secure retrieval."
        onClose={() => {
          if (!uploading) {
            setUploadOpen(false);
            setUploadError(null);
          }
        }}
        size="lg"
        busy={uploading}
        footer={
          <>
            <button
              type="button"
              className="button button-secondary"
              onClick={() => {
                setUploadOpen(false);
                setUploadError(null);
              }}
              disabled={uploading}
            >
              Cancel
            </button>
            <button type="submit" form="document-upload-form" className="button button-primary" disabled={uploading}>
              {uploading ? <span className="button-spinner" aria-hidden="true" /> : <Icon name="upload" size={15} />}
              {uploading ? "Uploading" : "Upload"}
            </button>
          </>
        }
      >
        <form id="document-upload-form" className="entity-form" onSubmit={handleUpload}>
          {uploadError ? (
            <div className="form-alert" role="alert">
              {uploadError}
            </div>
          ) : null}
          <div className="form-grid">
            <div className="form-col-span-2">
              <div className="form-field">
                <label className="field-label" htmlFor={fileInputId}>
                  File<span className="required-mark" aria-hidden="true"> *</span>
                </label>
                <input
                  id={fileInputId}
                  type="file"
                  required
                  onChange={(event) =>
                    setUploadForm((current) => ({
                      ...current,
                      file: event.target.files?.[0] ?? null
                    }))
                  }
                />
                {uploadForm.file ? (
                  <p className="field-help">
                    {uploadForm.file.name} · {formatBytes(uploadForm.file.size)}
                  </p>
                ) : null}
              </div>
            </div>
            <FormField
              label="Category"
              name="upload-category"
              type="select"
              value={uploadForm.category}
              onChange={(value) => setUploadForm((current) => ({ ...current, category: String(value) }))}
              options={categories}
              required
            />
            <FormField
              label="Linked entity"
              name="upload-entity-type"
              type="select"
              value={uploadForm.entityType}
              onChange={(value) => setUploadForm((current) => ({ ...current, entityType: String(value) }))}
              options={entityTypes}
              required
            />
            <FormField
              label="Entity ID"
              name="upload-entity-id"
              type="number"
              value={uploadForm.entityId}
              onChange={(value) => setUploadForm((current) => ({ ...current, entityId: String(value) }))}
              placeholder="Related record ID"
              required
            />
            <FormField
              label="Access level"
              name="upload-access-level"
              type="select"
              value={uploadForm.accessLevel}
              onChange={(value) => setUploadForm((current) => ({ ...current, accessLevel: String(value) }))}
              options={accessLevels}
              required
            />
          </div>
        </form>
      </Modal>

      <Modal
        open={editTarget !== null}
        title="Edit document details"
        description={editTarget ? documentName(editTarget) : undefined}
        onClose={() => {
          if (!saving) {
            setEditTarget(null);
            setEditError(null);
          }
        }}
        size="md"
        busy={saving}
        footer={
          <>
            <button
              type="button"
              className="button button-secondary"
              onClick={() => {
                setEditTarget(null);
                setEditError(null);
              }}
              disabled={saving}
            >
              Cancel
            </button>
            <button type="submit" form="document-edit-form" className="button button-primary" disabled={saving}>
              {saving ? <span className="button-spinner" aria-hidden="true" /> : null}
              {saving ? "Saving" : "Save changes"}
            </button>
          </>
        }
      >
        <form id="document-edit-form" className="entity-form" onSubmit={handleEdit}>
          {editError ? (
            <div className="form-alert" role="alert">
              {editError}
            </div>
          ) : null}
          <div className="form-grid">
            <FormField
              label="Category"
              name="edit-category"
              type="select"
              value={editForm.category}
              onChange={(value) => setEditForm((current) => ({ ...current, category: String(value) }))}
              options={categories}
              required
            />
            <FormField
              label="Linked entity"
              name="edit-entity-type"
              type="select"
              value={editForm.entityType}
              onChange={(value) => setEditForm((current) => ({ ...current, entityType: String(value) }))}
              options={entityTypes}
              required
            />
            <FormField
              label="Entity ID"
              name="edit-entity-id"
              type="number"
              value={editForm.entityId}
              onChange={(value) => setEditForm((current) => ({ ...current, entityId: String(value) }))}
            />
            <FormField
              label="Access level"
              name="edit-access-level"
              type="select"
              value={editForm.accessLevel}
              onChange={(value) => setEditForm((current) => ({ ...current, accessLevel: String(value) }))}
              options={accessLevels}
              required
            />
          </div>
        </form>
      </Modal>

      <Modal
        open={deleteTarget !== null}
        title="Delete document"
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
          Are you sure you want to delete <strong>{deleteTarget ? documentName(deleteTarget) : ""}</strong>?
        </p>
      </Modal>
    </div>
  );
}
