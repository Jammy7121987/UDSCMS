-- ============================================================
-- Seed reference data: Roles & Permissions (RBAC baseline)
-- ============================================================

INSERT INTO ROLE (RoleID, RoleName, Description) VALUES
    (uuid_generate_v4(), 'STUDENT', 'Graduating student requesting clearance'),
    (uuid_generate_v4(), 'DEPARTMENT_OFFICER', 'Reviews departmental clearance requests'),
    (uuid_generate_v4(), 'FINANCE_OFFICER', 'Verifies fee balances and grants financial clearance'),
    (uuid_generate_v4(), 'REGISTRAR', 'Manages graduation cohorts, sessions and final approval'),
    (uuid_generate_v4(), 'ADMINISTRATOR', 'Configures and maintains the system'),
    (uuid_generate_v4(), 'INTERNAL_AUDITOR', 'Reviews audit trails and reports');

INSERT INTO PERMISSION (PermissionID, PermissionName, Description) VALUES
    (uuid_generate_v4(), 'CLEARANCE_SUBMIT', 'Submit a clearance request'),
    (uuid_generate_v4(), 'CLEARANCE_VIEW_OWN', 'View own clearance status'),
    (uuid_generate_v4(), 'DEPARTMENT_APPROVE', 'Approve department clearance tasks'),
    (uuid_generate_v4(), 'DEPARTMENT_BULK_APPROVE', 'Bulk approve department clearance tasks'),
    (uuid_generate_v4(), 'FINANCE_IMPORT', 'Import finance balances'),
    (uuid_generate_v4(), 'FINANCE_APPROVE', 'Approve finance clearance'),
    (uuid_generate_v4(), 'REGISTRAR_APPROVE', 'Issue final registrar approval'),
    (uuid_generate_v4(), 'STUDENT_IMPORT', 'Import graduating students'),
    (uuid_generate_v4(), 'WORKFLOW_CONFIGURE', 'Configure workflow definitions'),
    (uuid_generate_v4(), 'USER_MANAGE', 'Manage users'),
    (uuid_generate_v4(), 'ROLE_MANAGE', 'Manage roles and permissions'),
    (uuid_generate_v4(), 'REPORT_VIEW', 'View reports'),
    (uuid_generate_v4(), 'AUDIT_VIEW', 'View audit logs');

-- Map permissions to roles
INSERT INTO ROLE_PERMISSION (RoleID, PermissionID)
SELECT r.RoleID, p.PermissionID FROM ROLE r, PERMISSION p
WHERE r.RoleName = 'STUDENT' AND p.PermissionName IN ('CLEARANCE_SUBMIT','CLEARANCE_VIEW_OWN');

INSERT INTO ROLE_PERMISSION (RoleID, PermissionID)
SELECT r.RoleID, p.PermissionID FROM ROLE r, PERMISSION p
WHERE r.RoleName = 'DEPARTMENT_OFFICER' AND p.PermissionName IN ('DEPARTMENT_APPROVE','DEPARTMENT_BULK_APPROVE','REPORT_VIEW');

INSERT INTO ROLE_PERMISSION (RoleID, PermissionID)
SELECT r.RoleID, p.PermissionID FROM ROLE r, PERMISSION p
WHERE r.RoleName = 'FINANCE_OFFICER' AND p.PermissionName IN ('FINANCE_IMPORT','FINANCE_APPROVE','REPORT_VIEW');

INSERT INTO ROLE_PERMISSION (RoleID, PermissionID)
SELECT r.RoleID, p.PermissionID FROM ROLE r, PERMISSION p
WHERE r.RoleName = 'REGISTRAR' AND p.PermissionName IN ('STUDENT_IMPORT','REGISTRAR_APPROVE','REPORT_VIEW');

INSERT INTO ROLE_PERMISSION (RoleID, PermissionID)
SELECT r.RoleID, p.PermissionID FROM ROLE r, PERMISSION p
WHERE r.RoleName = 'ADMINISTRATOR' AND p.PermissionName IN
    ('WORKFLOW_CONFIGURE','USER_MANAGE','ROLE_MANAGE','REPORT_VIEW','AUDIT_VIEW','STUDENT_IMPORT','FINANCE_IMPORT');

INSERT INTO ROLE_PERMISSION (RoleID, PermissionID)
SELECT r.RoleID, p.PermissionID FROM ROLE r, PERMISSION p
WHERE r.RoleName = 'INTERNAL_AUDITOR' AND p.PermissionName IN ('AUDIT_VIEW','REPORT_VIEW');

-- ============================================================
-- Baseline organizational data: one School / Department for ICT
-- (Administrator seeding requires a department FK)
-- ============================================================
INSERT INTO SCHOOL (SchoolID, SchoolCode, SchoolName) VALUES
    (uuid_generate_v4(), 'ADM', 'University Administration');

INSERT INTO DEPARTMENT (DepartmentID, SchoolID, DepartmentCode, DepartmentName)
SELECT uuid_generate_v4(), s.SchoolID, 'ICT', 'ICT Directorate'
FROM SCHOOL s WHERE s.SchoolCode = 'ADM';

-- ============================================================
-- Default administrator account
-- Username: admin  Password: ChangeMe!12345 (BCrypt hash below)
-- MUST be rotated immediately after first deployment.
-- ============================================================
INSERT INTO USER_ACCOUNT (UserID, DepartmentID, Username, PasswordHash, FullName, Email, Active)
SELECT uuid_generate_v4(), d.DepartmentID, 'admin',
       '$2b$12$IIMSrf8VylGlXiIErlpM1OWwxbMluQeOoOWHp7JNoK4CEJMiWYzFa',
       'System Administrator', 'admin@udscms.ac.ke', TRUE
FROM DEPARTMENT d WHERE d.DepartmentCode = 'ICT';

INSERT INTO USER_ROLE (UserID, RoleID)
SELECT u.UserID, r.RoleID FROM USER_ACCOUNT u, ROLE r
WHERE u.Username = 'admin' AND r.RoleName = 'ADMINISTRATOR';
