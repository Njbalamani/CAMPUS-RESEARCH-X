import type { AuthUser, EntityRow, PageData, SelectOption } from "../types";

export function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

export function getValue(row: EntityRow, path: string): unknown {
  return path.split(".").reduce<unknown>((current, part) => {
    if (isRecord(current)) {
      return current[part];
    }
    return undefined;
  }, row);
}

export function getString(row: EntityRow, ...keys: string[]): string {
  for (const key of keys) {
    const value = getValue(row, key);
    if (value !== undefined && value !== null && value !== "") {
      return String(value);
    }
  }
  return "";
}

export function referenceLabel(row: EntityRow, ...keys: string[]): string {
  for (const key of keys) {
    const value = getValue(row, key);
    if (isRecord(value)) {
      const nested = value.name ?? value.title ?? value.fullName ?? value.email;
      if (nested !== undefined && nested !== null && nested !== "") {
        return String(nested);
      }
    }
    if (Array.isArray(value)) {
      return value.map((item) => (isRecord(item) ? String(item.name ?? item.title ?? item) : String(item))).join(", ");
    }
    if (value !== undefined && value !== null && value !== "") {
      return String(value);
    }
  }
  return "—";
}

export function displayValue(value: unknown): string {
  if (value === null || value === undefined || value === "") {
    return "—";
  }
  if (typeof value === "boolean") {
    return value ? "Yes" : "No";
  }
  if (typeof value === "number") {
    return new Intl.NumberFormat("en-US").format(value);
  }
  if (Array.isArray(value)) {
    return value.map((item) => displayValue(item)).join(", ");
  }
  if (isRecord(value)) {
    return referenceLabel(value, "name", "title", "fullName", "email");
  }
  return String(value);
}

export function rowLabel(row: EntityRow): string {
  return getString(row, "title", "name", "fullName", "fileName", "patentNumber", "id") || "record";
}

export function normalizeStatus(value: unknown): string {
  return String(value ?? "").trim().replace(/\s+/g, "_").toUpperCase();
}

export function statusTone(value: unknown): string {
  const status = normalizeStatus(value);
  if (
    ["ACTIVE", "APPROVED", "COMPLETED", "GRANTED", "PUBLISHED", "PAID", "SUCCESS", "ACCEPTED", "EVALUATED"].includes(
      status
    )
  ) {
    return "success";
  }
  if (["PENDING", "SUBMITTED", "UNDER_REVIEW", "IN_REVIEW", "DRAFT", "PLANNING", "EVALUATING", "ALLOCATED"].includes(status)) {
    return "warning";
  }
  if (["REJECTED", "DENIED", "EXPIRED", "CANCELLED", "CANCELED", "SUSPENDED", "OVERDUE", "FAILED"].includes(status)) {
    return "danger";
  }
  if (["NEW", "OPEN", "IN_PROGRESS", "DISBURSED", "ONGOING"].includes(status)) {
    return "info";
  }
  return "neutral";
}

export function toPageData<T>(payload: unknown): PageData<T> {
  if (Array.isArray(payload)) {
    return {
      content: payload as T[],
      page: 0,
      totalElements: payload.length,
      totalPages: payload.length > 0 ? 1 : 0,
      size: payload.length
    };
  }
  if (isRecord(payload)) {
    const wrapped = payload.data;
    if (isRecord(wrapped)) {
      return toPageData<T>(wrapped);
    }
    const content = Array.isArray(payload.content) ? (payload.content as T[]) : [];
    const page = Number(payload.page ?? payload.number ?? 0);
    const size = Number(payload.size ?? (content.length || 10));
    const totalElements = Number(payload.totalElements ?? content.length);
    const totalPages = Number(
      payload.totalPages ?? (size > 0 ? Math.ceil(totalElements / size) : 0)
    );
    return {
      content,
      page: Number.isFinite(page) ? page : 0,
      size: Number.isFinite(size) ? size : 10,
      totalElements: Number.isFinite(totalElements) ? totalElements : content.length,
      totalPages: Number.isFinite(totalPages) ? totalPages : 0
    };
  }
  return { content: [], page: 0, totalElements: 0, totalPages: 0, size: 10 };
}

export function toList<T>(payload: unknown): T[] {
  if (Array.isArray(payload)) {
    return payload as T[];
  }
  if (isRecord(payload)) {
    if (Array.isArray(payload.content)) {
      return payload.content as T[];
    }
    if (Array.isArray(payload.data)) {
      return payload.data as T[];
    }
  }
  return [];
}

export function userFromPayload(payload: unknown): AuthUser | null {
  if (!isRecord(payload)) {
    return null;
  }
  const source = isRecord(payload.user) ? payload.user : payload;
  if (source.id === undefined && source.email === undefined) {
    return null;
  }
  const roles = Array.isArray(source.roles)
    ? source.roles.map((role) => String(role))
    : typeof source.role === "string"
      ? [source.role]
      : [];
  const user: AuthUser = {
    id: typeof source.id === "number" || typeof source.id === "string" ? source.id : "",
    email: String(source.email ?? ""),
    fullName: String(source.fullName ?? source.name ?? source.email ?? "User"),
    roles
  };
  if (typeof source.enabled === "boolean") {
    user.enabled = source.enabled;
  }
  if (typeof source.locked === "boolean") {
    user.locked = source.locked;
  }
  if (typeof source.lastLoginAt === "string" && source.lastLoginAt.trim() !== "") {
    user.lastLoginAt = source.lastLoginAt;
  }
  return user;
}

const ROLE_LABELS: Record<string, string> = {
  SUPER_ADMIN: "Super Administrator",
  RESEARCH_DIRECTOR: "Research Director",
  RESEARCH_COORDINATOR: "Research Coordinator",
  FACULTY_RESEARCHER: "Faculty Researcher",
  PRINCIPAL_INVESTIGATOR: "Principal Investigator",
  FINANCE_OFFICER: "Finance Officer",
  EXTERNAL_RESEARCH_COLLABORATOR: "External Collaborator",
  ADMIN: "Administrator",
  MANAGER: "Manager",
  RESEARCHER: "Researcher",
  FINANCE: "Finance",
  AUDITOR: "Auditor"
};

const ROLE_PRIORITY = [
  "SUPER_ADMIN",
  "RESEARCH_DIRECTOR",
  "RESEARCH_COORDINATOR",
  "PRINCIPAL_INVESTIGATOR",
  "FACULTY_RESEARCHER",
  "FINANCE_OFFICER",
  "EXTERNAL_RESEARCH_COLLABORATOR",
  "ADMIN",
  "MANAGER",
  "RESEARCHER",
  "FINANCE",
  "AUDITOR"
];

const ROLE_IMPLICATIONS: Record<string, string[]> = {
  SUPER_ADMIN: ["ADMIN", "MANAGER"],
  RESEARCH_DIRECTOR: ["MANAGER"],
  RESEARCH_COORDINATOR: ["MANAGER"],
  PRINCIPAL_INVESTIGATOR: ["RESEARCHER"],
  FACULTY_RESEARCHER: ["RESEARCHER"],
  FINANCE_OFFICER: ["FINANCE"],
  ADMIN: ["MANAGER"]
};

export function normalizeRole(role: string): string {
  return role.replace(/^ROLE_/i, "").trim().toUpperCase();
}

export function roleLabel(role: string): string {
  const normalized = normalizeRole(role);
  if (!normalized) {
    return "Member";
  }
  if (ROLE_LABELS[normalized]) {
    return ROLE_LABELS[normalized];
  }
  return normalized
    .toLowerCase()
    .split("_")
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(" ");
}

export function primaryRoleLabel(user: AuthUser | null): string {
  if (!user || user.roles.length === 0) {
    return "Member";
  }
  const normalized = user.roles.map(normalizeRole);
  const primary = ROLE_PRIORITY.find((role) => normalized.includes(role)) ?? normalized[0];
  return roleLabel(primary);
}

export function expandRoles(roles: string[]): Set<string> {
  const expanded = new Set(roles.map(normalizeRole).filter(Boolean));
  let changed = true;
  while (changed) {
    changed = false;
    Array.from(expanded).forEach((role) => {
      const implied = ROLE_IMPLICATIONS[role] ?? [];
      implied.forEach((nextRole) => {
        const normalized = normalizeRole(nextRole);
        if (normalized && !expanded.has(normalized)) {
          expanded.add(normalized);
          changed = true;
        }
      });
    });
  }
  return expanded;
}

export function userHasAnyRole(user: AuthUser | null, roles: string[]): boolean {
  if (!user) {
    return false;
  }
  const effective = expandRoles(user.roles);
  return roles.some((role) => effective.has(normalizeRole(role)));
}

export function lookupLabel(row: unknown, labelKey: string): string {
  if (!isRecord(row)) {
    return "";
  }
  const value = labelKey.split(".").reduce<unknown>((current, part) => {
    return isRecord(current) ? current[part] : undefined;
  }, row);
  if (value !== undefined && value !== null && value !== "") {
    return String(value);
  }
  return String(row.name ?? row.title ?? row.fullName ?? row.email ?? row.id ?? "");
}

export function lookupValue(row: unknown, valueKey: string): string {
  if (!isRecord(row)) {
    return "";
  }
  const value = row[valueKey];
  return value === undefined || value === null ? "" : String(value);
}

export function lookupOptions(rows: unknown[], labelKey: string, valueKey: string): SelectOption[] {
  return rows
    .map((row) => ({
      label: lookupLabel(row, labelKey),
      value: lookupValue(row, valueKey)
    }))
    .filter((option) => option.value !== "" && option.label !== "");
}
