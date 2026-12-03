package com.campusresearchx.crx.common;

public final class DomainEnums {

    private DomainEnums() {
    }

    public enum AppRole {
        SUPER_ADMIN,
        RESEARCH_DIRECTOR,
        RESEARCH_COORDINATOR,
        FACULTY_RESEARCHER,
        PRINCIPAL_INVESTIGATOR,
        FINANCE_OFFICER,
        EXTERNAL_RESEARCH_COLLABORATOR
    }

    public enum ResearcherStatus {
        ACTIVE,
        ON_LEAVE,
        INACTIVE
    }

    public enum ProjectStatus {
        DRAFT,
        SUBMITTED,
        UNDER_REVIEW,
        APPROVED,
        ACTIVE,
        ON_HOLD,
        COMPLETED,
        REJECTED
    }

    public enum ProjectCategory {
        BASIC_RESEARCH,
        APPLIED_RESEARCH,
        DEVELOPMENT,
        INTERDISCIPLINARY,
        CLINICAL_TRIAL,
        SOCIAL_SCIENCE,
        ENGINEERING,
        OTHER
    }

    public enum ProjectMemberRole {
        PRINCIPAL_INVESTIGATOR,
        CO_PRINCIPAL_INVESTIGATOR,
        RESEARCHER,
        RESEARCH_ASSISTANT,
        EXTERNAL_COLLABORATOR
    }

    public enum Decision {
        APPROVED,
        REJECTED,
        RETURNED
    }

    public enum OpportunityStatus {
        OPEN,
        CLOSED,
        CANCELLED
    }

    public enum ApplicationStatus {
        DRAFT,
        SUBMITTED,
        UNDER_REVIEW,
        APPROVED,
        REJECTED,
        WITHDRAWN
    }

    public enum BudgetStatus {
        DRAFT,
        ALLOCATED,
        ACTIVE,
        CLOSED
    }

    public enum DisbursementStatus {
        PENDING,
        APPROVED,
        PAID,
        REJECTED
    }

    public enum ExpenseStatus {
        DRAFT,
        SUBMITTED,
        APPROVED,
        PAID,
        REJECTED
    }

    public enum MilestoneStatus {
        PENDING,
        IN_PROGRESS,
        SUBMITTED,
        APPROVED,
        REJECTED,
        OVERDUE
    }

    public enum PublicationStatus {
        DRAFT,
        SUBMITTED,
        UNDER_REVIEW,
        APPROVED,
        PUBLISHED,
        REJECTED
    }

    public enum PublicationType {
        JOURNAL,
        CONFERENCE,
        BOOK_CHAPTER,
        WORKSHOP,
        OTHER
    }

    public enum InnovationStatus {
        DISCOVERY,
        PROTOTYPE,
        REGISTERED,
        COMMERCIALIZED,
        ARCHIVED
    }

    public enum PatentStatus {
        DRAFT,
        FILED,
        PUBLISHED,
        GRANTED,
        REJECTED,
        EXPIRED
    }

    public enum DocumentCategory {
        PROPOSAL,
        GRANT,
        BUDGET,
        MILESTONE_EVIDENCE,
        PUBLICATION,
        PATENT,
        PROGRESS_REPORT,
        APPROVAL,
        CONTRACT,
        OTHER
    }

    public enum AccessLevel {
        PUBLIC,
        INTERNAL,
        RESTRICTED
    }

    public enum NotificationType {
        INFO,
        MILESTONE_DUE,
        MILESTONE_OVERDUE,
        GRANT_DECISION,
        PATENT_EXPIRY,
        APPROVAL_REQUEST,
        SYSTEM
    }

    public enum AuditAction {
        CREATE,
        UPDATE,
        DELETE,
        SUBMIT,
        APPROVE,
        REJECT,
        LOGIN,
        LOGOUT,
        UPLOAD,
        DOWNLOAD,
        ASSIGN,
        REVIEW
    }
}
