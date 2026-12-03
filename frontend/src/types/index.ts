import type { ReactNode } from "react";

export type EntityId = number | string;

export interface EntityRow {
  id?: EntityId;
  [key: string]: unknown;
}

export interface PageData<T> {
  content: T[];
  page: number;
  totalElements: number;
  totalPages: number;
  size: number;
}

export interface AuthUser {
  id: EntityId;
  email: string;
  fullName: string;
  roles: string[];
  enabled?: boolean;
  locked?: boolean;
  lastLoginAt?: string;
}

export interface LoginResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: AuthUser;
}

export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  tokenType?: string;
  expiresIn?: number;
}

export interface Researcher extends EntityRow {
  fullName?: string;
  email?: string;
  phone?: string;
  departmentId?: EntityId;
  departmentName?: string;
  designation?: string;
  specialization?: string;
  status?: string;
  joinDate?: string;
}

export interface Department extends EntityRow {
  name?: string;
  code?: string;
  faculty?: string;
  description?: string;
  headResearcherId?: EntityId;
  headResearcherName?: string;
  status?: string;
}

export interface Project extends EntityRow {
  title?: string;
  description?: string;
  departmentId?: EntityId;
  departmentName?: string;
  leadResearcherId?: EntityId;
  leadResearcherName?: string;
  status?: string;
  startDate?: string;
  endDate?: string;
  budget?: number;
  fundingSource?: string;
  progress?: number;
}

export interface GrantOpportunity extends EntityRow {
  title?: string;
  funder?: string;
  description?: string;
  category?: string;
  amountMin?: number;
  amountMax?: number;
  deadline?: string;
  status?: string;
}

export interface GrantApplication extends EntityRow {
  grantOpportunityId?: EntityId;
  grantOpportunityTitle?: string;
  projectId?: EntityId;
  projectTitle?: string;
  researcherId?: EntityId;
  researcherName?: string;
  requestedAmount?: number;
  status?: string;
  submissionDate?: string;
  summary?: string;
  score?: number;
  evaluationComments?: string;
}

export interface Budget extends EntityRow {
  projectId?: EntityId;
  projectTitle?: string;
  fiscalYear?: string;
  totalAmount?: number;
  allocatedAmount?: number;
  disbursedAmount?: number;
  spentAmount?: number;
  utilizationPercentage?: number;
  status?: string;
}

export interface Milestone extends EntityRow {
  projectId?: EntityId;
  projectTitle?: string;
  title?: string;
  description?: string;
  dueDate?: string;
  completionDate?: string;
  status?: string;
  progress?: number;
  reviewComments?: string;
}

export interface Publication extends EntityRow {
  title?: string;
  authors?: string;
  journal?: string;
  doi?: string;
  publicationDate?: string;
  status?: string;
  abstractText?: string;
  abstract?: string;
  citationCount?: number;
}

export interface Patent extends EntityRow {
  title?: string;
  patentNumber?: string;
  inventors?: string;
  filingDate?: string;
  grantDate?: string;
  expiryDate?: string;
  status?: string;
  description?: string;
  daysUntilExpiry?: number;
}

export interface Innovation extends EntityRow {
  title?: string;
  category?: string;
  description?: string;
  status?: string;
  ownerResearcherId?: EntityId;
  ownerResearcherName?: string;
  developmentDate?: string;
}

export interface CollaborationGroup extends EntityRow {
  name?: string;
  description?: string;
  leadResearcherId?: EntityId;
  leadResearcherName?: string;
  members?: string;
  memberCount?: number;
  status?: string;
}

export interface DocumentRecord extends EntityRow {
  fileName?: string;
  title?: string;
  name?: string;
  category?: string;
  entityType?: string;
  entityId?: EntityId;
  accessLevel?: string;
  contentType?: string;
  fileSize?: number;
  uploadedAt?: string;
  createdAt?: string;
  uploadedBy?: string;
}

export interface AppNotification extends EntityRow {
  title?: string;
  message?: string;
  read?: boolean;
  isRead?: boolean;
  type?: string;
  createdAt?: string;
  createdDate?: string;
}

export interface AuditLog extends EntityRow {
  timestamp?: string;
  createdAt?: string;
  actor?: string;
  userEmail?: string;
  userName?: string;
  action?: string;
  entityType?: string;
  entityId?: EntityId;
  details?: string;
  description?: string;
  ipAddress?: string;
  status?: string;
}

export interface ChartDatum {
  name: string;
  count?: number;
  projects?: number;
  grants?: number;
}

export interface DepartmentActivityDatum {
  name: string;
  projects: number;
}

export interface MonthlyTrendDatum {
  month: string;
  projects: number;
  grants: number;
}

export interface BudgetUtilizationDatum {
  project: string;
  utilizationPercentage: number;
  totalBudget?: number;
  spentAmount?: number;
  allocatedAmount?: number;
  id?: EntityId;
}

export interface DashboardAnalytics {
  totalProjects: number;
  activeProjects: number;
  completedProjects: number;
  pendingGrantApplications: number;
  totalApprovedFunding: number;
  publicationsCount: number;
  patentsCount: number;
  activeResearchers: number;
  departmentActivity: DepartmentActivityDatum[];
  publicationStats: ChartDatum[];
  patentStats: ChartDatum[];
  budgetUtilization: BudgetUtilizationDatum[];
  monthlyTrend: MonthlyTrendDatum[];
}

export interface PerformanceAnalytics {
  [key: string]: unknown;
}

export interface SelectOption {
  label: string;
  value: string;
}

export interface LookupConfig {
  endpoint: string;
  labelKey: string;
  valueKey?: string;
}

export type FormFieldType =
  | "text"
  | "email"
  | "password"
  | "number"
  | "date"
  | "datetime-local"
  | "textarea"
  | "select"
  | "checkbox";

export interface FormFieldConfig {
  name: string;
  label: string;
  type?: FormFieldType;
  required?: boolean;
  placeholder?: string;
  options?: SelectOption[];
  lookup?: LookupConfig;
  defaultValue?: string | number | boolean;
  min?: number;
  max?: number;
  step?: number;
  colSpan?: 1 | 2;
  numeric?: boolean;
  help?: string;
  disabled?: boolean;
}

export interface TableColumn<T extends EntityRow> {
  key: string;
  header: string;
  render?: (row: T) => ReactNode;
  align?: "left" | "center" | "right";
  className?: string;
}

export interface FilterConfig {
  name: string;
  label: string;
  options: SelectOption[];
}

export type ToastKind = "success" | "error" | "info";

export interface ToastMessage {
  id: number;
  kind: ToastKind;
  message: string;
}
