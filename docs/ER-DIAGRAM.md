# CampusResearchX Entity-Relationship Diagram

The diagram below documents the logical data model for CampusResearchX. Most tables use a `BIGINT` identity primary key and shared audit columns (`version`, `created_at`, `updated_at`). The `documents` table uses a `UUID` primary key. Enumerations are stored as `VARCHAR` values via JPA `@Enumerated(EnumType.STRING)`.

```mermaid
erDiagram
    USERS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        varchar email UK
        varchar password_hash
        varchar full_name
        boolean enabled
        boolean locked
        timestamptz last_login_at
    }

    ROLES {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        varchar name UK
        varchar description
    }

    USER_ROLES {
        bigint user_id PK, FK
        bigint role_id PK, FK
    }

    DEPARTMENTS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        varchar name UK
        varchar code UK
        varchar description
        varchar email
        varchar phone
        varchar head_of_department
        boolean active
    }

    RESEARCHERS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        varchar employee_id UK
        varchar first_name
        varchar last_name
        varchar email UK
        varchar phone
        varchar designation
        varchar specialization
        varchar orcid_id
        varchar highest_qualification
        integer research_experience_years
        varchar bio
        date joined_date
        varchar status
        bigint department_id FK
        bigint user_id FK, UK
    }

    RESEARCH_QUALIFICATIONS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint researcher_id FK
        varchar degree
        varchar institution
        varchar field_of_study
        integer start_year
        integer end_year
        varchar grade
    }

    RESEARCH_EXPERIENCES {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint researcher_id FK
        varchar employer
        varchar position
        date start_date
        date end_date
        varchar description
    }

    RESEARCH_PROJECTS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        varchar code UK
        varchar title
        varchar abstract_text
        varchar objectives
        varchar category
        varchar status
        date start_date
        date end_date
        timestamptz approval_date
        timestamptz completed_at
        bigint principal_investigator_id FK
        bigint department_id FK
    }

    PROJECT_MEMBERS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint project_id FK
        bigint researcher_id FK
        varchar role
        varchar responsibility
        date joined_at
        boolean active
    }

    PROJECT_APPROVALS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint project_id FK
        bigint reviewer_id FK
        varchar decision
        varchar comments
        timestamptz decided_at
    }

    GRANT_OPPORTUNITIES {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        varchar code UK
        varchar title
        varchar funding_organization
        varchar description
        varchar eligibility
        numeric total_funding_available
        varchar currency
        date opening_date
        date deadline
        varchar status
        varchar website_url
        varchar contact_email
    }

    GRANT_APPLICATIONS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        varchar code UK
        varchar title
        varchar summary
        numeric requested_amount
        numeric approved_amount
        varchar status
        timestamptz submitted_at
        timestamptz evaluated_at
        integer evaluation_score
        varchar evaluation_comments
        bigint project_id FK
        bigint opportunity_id FK
        bigint submitted_by_id FK
        bigint evaluator_id FK
    }

    GRANT_APPLICATION_HISTORY {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint application_id FK
        varchar from_status
        varchar to_status
        varchar action
        bigint actor_id FK
        varchar comments
        timestamptz occurred_at
    }

    BUDGETS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint project_id FK, UK
        numeric total_amount
        numeric allocated_amount
        varchar currency
        varchar status
        varchar notes
        bigint approved_by_id FK
        timestamptz approved_at
    }

    BUDGET_ALLOCATIONS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint budget_id FK
        varchar category
        varchar description
        numeric amount
        timestamptz allocated_at
        bigint allocated_by_id FK
    }

    FUNDING_DISBURSEMENTS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        varchar reference UK
        bigint budget_id FK
        numeric amount
        date scheduled_date
        date paid_date
        varchar status
        bigint approved_by_id FK
        timestamptz approved_at
        varchar remarks
    }

    EXPENSES {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint budget_id FK
        varchar category
        varchar description
        numeric amount
        date expense_date
        bigint receipt_document_id
        varchar status
        bigint submitted_by_id FK
        bigint approved_by_id FK
        timestamptz approved_at
        varchar remarks
    }

    MILESTONES {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint project_id FK
        varchar title
        varchar description
        bigint owner_id FK
        date due_date
        varchar status
        integer progress_percentage
        bigint evidence_document_id
        timestamptz submitted_at
        timestamptz completed_at
    }

    MILESTONE_REVIEWS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint milestone_id FK
        bigint reviewer_id FK
        varchar decision
        varchar comments
        timestamptz reviewed_at
    }

    PUBLICATIONS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        varchar title
        varchar abstract_text
        varchar type
        varchar journal_name
        varchar conference_name
        varchar volume
        varchar issue
        varchar pages
        varchar doi UK
        varchar url
        date publication_date
        varchar status
        bigint project_id FK
        bigint submitted_by_id FK
        bigint approved_by_id FK
        timestamptz submitted_at
        timestamptz approved_at
    }

    PUBLICATION_AUTHORS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint publication_id FK
        bigint researcher_id FK
        integer author_order
        boolean corresponding_author
    }

    PUBLICATION_HISTORY {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint publication_id FK
        varchar from_status
        varchar to_status
        varchar action
        bigint actor_id FK
        varchar comments
        timestamptz occurred_at
    }

    INNOVATIONS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        varchar title
        varchar description
        varchar category
        varchar status
        date registration_date
        bigint project_id FK
        bigint created_by_id FK
    }

    PATENTS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        varchar application_number UK
        varchar title
        varchar abstract_text
        varchar jurisdiction
        varchar patent_office
        date filing_date
        date grant_date
        date expiry_date
        varchar status
        bigint innovation_id FK
    }

    PATENT_INVENTORS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint patent_id FK
        bigint researcher_id FK
        integer inventor_order
        varchar contribution
    }

    COLLABORATION_GROUPS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        varchar name
        varchar description
        bigint project_id FK
        bigint created_by_id FK
        boolean active
    }

    COLLABORATION_MEMBERS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint group_id FK
        bigint researcher_id FK
        varchar role
        varchar responsibility
        varchar invitation_status
        date joined_at
        boolean active
    }

    COLLABORATION_ACTIVITIES {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint group_id FK
        varchar title
        varchar description
        date activity_date
        bigint created_by_id FK
    }

    DOCUMENTS {
        uuid id PK
        varchar name
        varchar original_file_name
        varchar content_type
        bigint file_size
        varchar storage_path
        varchar checksum
        varchar category
        varchar entity_type
        varchar entity_id
        varchar access_level
        integer version
        uuid version_group_id
        boolean active
        bigint uploaded_by_id FK
        timestamptz uploaded_at
    }

    DOCUMENT_AUDIT {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        uuid document_id FK
        varchar action
        bigint actor_id FK
        varchar details
        timestamptz occurred_at
    }

    NOTIFICATIONS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        bigint recipient_id FK
        varchar title
        varchar message
        varchar type
        boolean read
        date due_date
        varchar related_entity_type
        varchar related_entity_id
        timestamptz created_at
    }

    AUDIT_LOGS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        varchar entity_type
        varchar entity_id
        varchar action
        varchar actor_email
        varchar details
        varchar ip_address
        timestamptz occurred_at
    }

    REFRESH_TOKENS {
        bigint id PK
        bigint version
        timestamptz created_at
        timestamptz updated_at
        varchar token_hash UK
        bigint user_id FK
        timestamptz expires_at
        boolean revoked
        timestamptz revoked_at
        varchar user_agent
        varchar ip_address
    }

    USERS ||--o{ USER_ROLES : "assigned"
    ROLES ||--o{ USER_ROLES : "grants"
    USERS ||--o| RESEARCHERS : "profile"
    DEPARTMENTS ||--o{ RESEARCHERS : "employs"
    RESEARCHERS ||--o{ RESEARCH_QUALIFICATIONS : "holds"
    RESEARCHERS ||--o{ RESEARCH_EXPERIENCES : "gains"

    DEPARTMENTS ||--o{ RESEARCH_PROJECTS : "hosts"
    RESEARCHERS ||--o{ RESEARCH_PROJECTS : "leads as PI"
    RESEARCH_PROJECTS ||--o{ PROJECT_MEMBERS : "includes"
    RESEARCHERS ||--o{ PROJECT_MEMBERS : "joins"
    RESEARCH_PROJECTS ||--o{ PROJECT_APPROVALS : "requires"
    USERS ||--o{ PROJECT_APPROVALS : "reviews"

    GRANT_OPPORTUNITIES ||--o{ GRANT_APPLICATIONS : "receives"
    RESEARCH_PROJECTS ||--o{ GRANT_APPLICATIONS : "funded by"
    USERS ||--o{ GRANT_APPLICATIONS : "submits"
    USERS ||--o{ GRANT_APPLICATIONS : "evaluates"
    GRANT_APPLICATIONS ||--o{ GRANT_APPLICATION_HISTORY : "transitions"
    USERS ||--o{ GRANT_APPLICATION_HISTORY : "acts"

    RESEARCH_PROJECTS ||--o| BUDGETS : "has"
    BUDGETS ||--o{ BUDGET_ALLOCATIONS : "allocates"
    USERS ||--o{ BUDGET_ALLOCATIONS : "allocates"
    USERS ||--o{ BUDGETS : "approves"
    BUDGETS ||--o{ FUNDING_DISBURSEMENTS : "disburses"
    USERS ||--o{ FUNDING_DISBURSEMENTS : "approves"
    BUDGETS ||--o{ EXPENSES : "incurs"
    USERS ||--o{ EXPENSES : "submits"
    USERS ||--o{ EXPENSES : "approves"

    RESEARCH_PROJECTS ||--o{ MILESTONES : "tracks"
    RESEARCHERS ||--o{ MILESTONES : "owns"
    MILESTONES ||--o{ MILESTONE_REVIEWS : "reviewed by"
    USERS ||--o{ MILESTONE_REVIEWS : "reviews"

    RESEARCH_PROJECTS ||--o{ PUBLICATIONS : "produces"
    PUBLICATIONS ||--o{ PUBLICATION_AUTHORS : "credited"
    RESEARCHERS ||--o{ PUBLICATION_AUTHORS : "authors"
    PUBLICATIONS ||--o{ PUBLICATION_HISTORY : "transitions"
    USERS ||--o{ PUBLICATION_HISTORY : "acts"
    USERS ||--o{ PUBLICATIONS : "submits"
    USERS ||--o{ PUBLICATIONS : "approves"

    RESEARCH_PROJECTS ||--o{ INNOVATIONS : "generates"
    USERS ||--o{ INNOVATIONS : "creates"
    INNOVATIONS ||--o{ PATENTS : "protected by"
    PATENTS ||--o{ PATENT_INVENTORS : "names"
    RESEARCHERS ||--o{ PATENT_INVENTORS : "invents"

    RESEARCH_PROJECTS ||--o{ COLLABORATION_GROUPS : "anchors"
    USERS ||--o{ COLLABORATION_GROUPS : "creates"
    COLLABORATION_GROUPS ||--o{ COLLABORATION_MEMBERS : "includes"
    RESEARCHERS ||--o{ COLLABORATION_MEMBERS : "participates"
    COLLABORATION_GROUPS ||--o{ COLLABORATION_ACTIVITIES : "logs"
    USERS ||--o{ COLLABORATION_ACTIVITIES : "records"

    USERS ||--o{ DOCUMENTS : "uploads"
    DOCUMENTS ||--o{ DOCUMENT_AUDIT : "audited"
    USERS ||--o{ DOCUMENT_AUDIT : "acts"
    USERS ||--o{ NOTIFICATIONS : "receives"
    USERS ||--o{ AUDIT_LOGS : "generates"
    USERS ||--o{ REFRESH_TOKENS : "owns"
```

## Key Constraints and Cardinalities

- A user may have many roles and a role may belong to many users through `user_roles` (many-to-many).
- A user has at most one researcher profile; a researcher may optionally map to one user (`user_id` is unique).
- A researcher belongs to exactly one department.
- A research project belongs to one department and has one principal investigator; it may have many members, approvals, milestones, publications, innovations, grants, and collaboration groups.
- Each project has at most one budget (`project_id` is unique on `budgets`).
- Grant applications reference one project and optionally one opportunity, submitter, and evaluator. They may have many history records.
- Budgets own many allocations, disbursements, and expenses.
- Milestones belong to one project and optionally one owner, and may have many reviews.
- Publications have many authors (unique per publication/researcher) and many history records.
- Innovations have many patents; patents have many inventors (unique per patent/researcher).
- Collaboration groups have many members (unique per group/researcher) and activities.
- Documents are UUID-keyed and may have many audit records. `expenses.receipt_document_id` and `milestones.evidence_document_id` are soft references to `documents.id`.
- Notifications and audit logs reference users by FK or actor email depending on the table.
- Refresh tokens are unique by `token_hash` and belong to a user.
