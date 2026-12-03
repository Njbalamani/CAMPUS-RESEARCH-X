-- ============================================================================
-- CampusResearchX - Synthetic Reference Seed Data
-- ----------------------------------------------------------------------------
-- WARNING: This file contains SYNTHETIC data for reference and demos only.
-- The password hashes below are PLACEHOLDERS and are NOT valid bcrypt hashes.
-- Replace them by registering users through the application or by generating
-- real bcrypt hashes before relying on these accounts.
--
-- Inserts are ordered to satisfy foreign keys. Requires database/schema.sql.
-- ============================================================================

BEGIN;

-- Roles referenced by the two users
INSERT INTO roles (id, version, created_at, updated_at, name, description) VALUES
    (1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'RESEARCH_DIRECTOR', 'Approves projects, grants and research strategy'),
    (2, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'FACULTY_RESEARCHER', 'Creates research records and publications');

-- Two users
INSERT INTO users (id, version, created_at, updated_at, email, password_hash, full_name, enabled, locked) VALUES
    (1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'director@campusresearchx.edu',
     '$2a$12$SYNTHETICPLACEHOLDERHASH000000000000000000000000000000000000', 'Dr. Maya Director', TRUE, FALSE),
    (2, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'faculty@campusresearchx.edu',
     '$2a$12$SYNTHETICPLACEHOLDERHASH111111111111111111111111111111111111', 'Dr. Asha Menon', TRUE, FALSE);

INSERT INTO user_roles (user_id, role_id) VALUES
    (1, 1),
    (2, 2);

-- Two departments
INSERT INTO departments (id, version, created_at, updated_at, name, code, description, email, phone, head_of_department, active) VALUES
    (1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'Computer Science', 'CSE',
     'Artificial intelligence, data science and cybersecurity', 'cse@campusresearchx.edu', '+1-555-0101', 'TBA', TRUE),
    (2, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'Electronics and Communication', 'ECE',
     'Embedded systems, sensors and communications', 'ece@campusresearchx.edu', '+1-555-0102', 'TBA', TRUE);

-- Two researchers
INSERT INTO researchers (id, version, created_at, updated_at, employee_id, first_name, last_name, email, phone,
                         designation, specialization, orcid_id, highest_qualification, research_experience_years,
                         bio, joined_date, status, department_id, user_id) VALUES
    (1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'EMP-1001', 'Asha', 'Menon', 'asha.menon@campusresearchx.edu',
     '+1-555-0201', 'Professor', 'Artificial Intelligence', '0000-0001-1234-5678', 'PhD', 18,
     'Synthetic faculty researcher profile', DATE '2015-07-01', 'ACTIVE', 1, 2),
    (2, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'EMP-1002', 'Rajesh', 'Kumar', 'rajesh.kumar@campusresearchx.edu',
     '+1-555-0202', 'Associate Professor', 'Wireless Sensor Networks', '0000-0002-2345-6789', 'PhD', 12,
     'Synthetic principal investigator profile', DATE '2016-01-01', 'ACTIVE', 2, 1);

-- One research project
INSERT INTO research_projects (id, version, created_at, updated_at, code, title, abstract_text, objectives,
                               category, status, start_date, end_date, approval_date, completed_at,
                               principal_investigator_id, department_id) VALUES
    (1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'PRJ-2026-0001', 'AI-Driven Campus Health Analytics',
     'Applied machine learning for student wellness prediction',
     'Build privacy-preserving analytics and an early-warning dashboard',
     'APPLIED_RESEARCH', 'ACTIVE', DATE '2026-01-10', DATE '2026-12-31',
     CURRENT_TIMESTAMP, NULL, 1, 1);

-- One grant opportunity
INSERT INTO grant_opportunities (id, version, created_at, updated_at, code, title, funding_organization,
                                 description, eligibility, total_funding_available, currency, opening_date,
                                 deadline, status, website_url, contact_email) VALUES
    (1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'OPP-2026-0001', 'National Research Foundation Grant',
     'National Research Foundation', 'Research infrastructure and investigator grants',
     'Open to faculty researchers', 2500000.00, 'USD', DATE '2026-01-01', DATE '2026-12-31',
     'OPEN', 'https://example.org/nrf-grant', 'grants@example.org');

-- One grant application
INSERT INTO grant_applications (id, version, created_at, updated_at, code, title, summary, requested_amount,
                                approved_amount, status, submitted_at, evaluated_at, evaluation_score,
                                evaluation_comments, project_id, opportunity_id, submitted_by_id, evaluator_id) VALUES
    (1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'GRA-2026-0001', 'Campus Health Analytics Scale-Up',
     'Funding request for AI-Driven Campus Health Analytics', 85000.00, 85000.00, 'APPROVED',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 92, 'Strong proposal with clear outcomes',
     1, 1, 2, 1);

-- One budget for the project
INSERT INTO budgets (id, version, created_at, updated_at, project_id, total_amount, allocated_amount,
                     currency, status, notes, approved_by_id, approved_at) VALUES
    (1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 1, 85000.00, 85000.00, 'USD', 'ACTIVE',
     'Synthetic approved budget', 1, CURRENT_TIMESTAMP);

-- One milestone
INSERT INTO milestones (id, version, created_at, updated_at, project_id, title, description, owner_id,
                        due_date, status, progress_percentage, evidence_document_id, submitted_at, completed_at) VALUES
    (1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 1, 'Ethics approval and data dictionary',
     'Complete ethics approval and finalize data dictionary', 1, DATE '2026-06-30',
     'APPROVED', 100, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- One publication
INSERT INTO publications (id, version, created_at, updated_at, title, abstract_text, type, journal_name,
                          conference_name, volume, issue, pages, doi, url, publication_date, status,
                          project_id, submitted_by_id, approved_by_id, submitted_at, approved_at) VALUES
    (1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'AI-Based Early Warning for Student Wellness',
     'Synthetic publication record for AI-Based Early Warning for Student Wellness',
     'JOURNAL', 'Journal of Campus Health Informatics', NULL, '12', '3', '45-60',
     '10.1000/crx.2026.001', 'https://doi.org/10.1000/crx.2026.001', DATE '2026-09-15',
     'PUBLISHED', 1, 2, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Keep identity sequences ahead of explicitly inserted IDs
SELECT setval(pg_get_serial_sequence('roles', 'id'), (SELECT MAX(id) FROM roles));
SELECT setval(pg_get_serial_sequence('users', 'id'), (SELECT MAX(id) FROM users));
SELECT setval(pg_get_serial_sequence('departments', 'id'), (SELECT MAX(id) FROM departments));
SELECT setval(pg_get_serial_sequence('researchers', 'id'), (SELECT MAX(id) FROM researchers));
SELECT setval(pg_get_serial_sequence('research_projects', 'id'), (SELECT MAX(id) FROM research_projects));
SELECT setval(pg_get_serial_sequence('grant_opportunities', 'id'), (SELECT MAX(id) FROM grant_opportunities));
SELECT setval(pg_get_serial_sequence('grant_applications', 'id'), (SELECT MAX(id) FROM grant_applications));
SELECT setval(pg_get_serial_sequence('budgets', 'id'), (SELECT MAX(id) FROM budgets));
SELECT setval(pg_get_serial_sequence('milestones', 'id'), (SELECT MAX(id) FROM milestones));
SELECT setval(pg_get_serial_sequence('publications', 'id'), (SELECT MAX(id) FROM publications));

COMMIT;
