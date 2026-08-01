-- ============================================================
-- UDSCMS-010 Database Schema & SQL Definition
-- PostgreSQL 16
-- ============================================================

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ============================================================
-- 1. SCHOOL
-- ============================================================
CREATE TABLE SCHOOL
(
    SchoolID    UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    SchoolCode  VARCHAR(20) UNIQUE NOT NULL,
    SchoolName  VARCHAR(200) NOT NULL,
    Status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    CreatedAt   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CreatedBy   UUID,
    UpdatedAt   TIMESTAMP,
    UpdatedBy   UUID,
    Deleted     BOOLEAN DEFAULT FALSE,
    DeletedAt   TIMESTAMP
);

-- ============================================================
-- 2. DEPARTMENT
-- ============================================================
CREATE TABLE DEPARTMENT
(
    DepartmentID    UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    SchoolID        UUID NOT NULL,
    DepartmentCode  VARCHAR(20) UNIQUE,
    DepartmentName  VARCHAR(200) NOT NULL,
    Status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    CreatedAt       TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CreatedBy       UUID,
    UpdatedAt       TIMESTAMP,
    UpdatedBy       UUID,
    Deleted         BOOLEAN DEFAULT FALSE,
    DeletedAt       TIMESTAMP,
    CONSTRAINT FK_DEPARTMENT_SCHOOL
        FOREIGN KEY (SchoolID) REFERENCES SCHOOL (SchoolID)
);

-- ============================================================
-- 3. PROGRAMME
-- ============================================================
CREATE TABLE PROGRAMME
(
    ProgrammeID     UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    DepartmentID    UUID NOT NULL,
    ProgrammeCode   VARCHAR(30) UNIQUE,
    ProgrammeName   VARCHAR(250) NOT NULL,
    Level           VARCHAR(30),
    Duration        INTEGER,
    Status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    CreatedAt       TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CreatedBy       UUID,
    UpdatedAt       TIMESTAMP,
    UpdatedBy       UUID,
    Deleted         BOOLEAN DEFAULT FALSE,
    DeletedAt       TIMESTAMP,
    CONSTRAINT FK_PROGRAMME_DEPARTMENT
        FOREIGN KEY (DepartmentID) REFERENCES DEPARTMENT (DepartmentID)
);

-- ============================================================
-- 4. GRADUATION_COHORT
-- ============================================================
CREATE TABLE GRADUATION_COHORT
(
    CohortID            UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    AcademicYear        VARCHAR(20) NOT NULL,
    GraduationName      VARCHAR(100) NOT NULL,
    GraduationDate      DATE,
    ClearanceOpenDate   DATE,
    ClearanceCloseDate  DATE,
    Status              VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    CreatedAt           TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CreatedBy           UUID,
    UpdatedAt           TIMESTAMP,
    UpdatedBy           UUID,
    Deleted             BOOLEAN DEFAULT FALSE,
    DeletedAt           TIMESTAMP
);

-- ============================================================
-- 5. STUDENT
-- ============================================================
CREATE TABLE STUDENT
(
    StudentID           UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    CohortID            UUID NOT NULL,
    ProgrammeID         UUID NOT NULL,
    UserID              UUID UNIQUE,
    RegistrationNumber  VARCHAR(30) UNIQUE NOT NULL,
    AdmissionNumber     VARCHAR(30),
    NationalID          VARCHAR(30),
    FirstName           VARCHAR(100) NOT NULL,
    MiddleName          VARCHAR(100),
    LastName            VARCHAR(100) NOT NULL,
    Gender              VARCHAR(20),
    Email               VARCHAR(200),
    PhoneNumber         VARCHAR(30),
    Status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    CreatedAt           TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CreatedBy           UUID,
    UpdatedAt           TIMESTAMP,
    UpdatedBy           UUID,
    Deleted             BOOLEAN DEFAULT FALSE,
    DeletedAt            TIMESTAMP,
    CONSTRAINT FK_STUDENT_PROGRAMME
        FOREIGN KEY (ProgrammeID) REFERENCES PROGRAMME (ProgrammeID),
    CONSTRAINT FK_STUDENT_COHORT
        FOREIGN KEY (CohortID) REFERENCES GRADUATION_COHORT (CohortID)
);

-- ============================================================
-- 6. ROLE / PERMISSION / USER_ACCOUNT
-- ============================================================
CREATE TABLE ROLE
(
    RoleID      UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    RoleName    VARCHAR(100) UNIQUE NOT NULL,
    Description TEXT,
    CreatedAt   TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE PERMISSION
(
    PermissionID    UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    PermissionName  VARCHAR(150) UNIQUE NOT NULL,
    Description     TEXT
);

CREATE TABLE ROLE_PERMISSION
(
    RoleID       UUID NOT NULL,
    PermissionID UUID NOT NULL,
    PRIMARY KEY (RoleID, PermissionID),
    CONSTRAINT FK_RP_ROLE FOREIGN KEY (RoleID) REFERENCES ROLE (RoleID),
    CONSTRAINT FK_RP_PERMISSION FOREIGN KEY (PermissionID) REFERENCES PERMISSION (PermissionID)
);

CREATE TABLE USER_ACCOUNT
(
    UserID              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    DepartmentID        UUID,
    Username            VARCHAR(100) UNIQUE NOT NULL,
    PasswordHash        TEXT NOT NULL,
    FullName            VARCHAR(200) NOT NULL,
    Email               VARCHAR(200) UNIQUE NOT NULL,
    Active              BOOLEAN DEFAULT TRUE,
    FailedLoginAttempts INTEGER DEFAULT 0,
    LockedUntil         TIMESTAMP,
    PasswordChangedAt   TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    LastLogin           TIMESTAMP,
    CreatedAt           TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CreatedBy           UUID,
    UpdatedAt           TIMESTAMP,
    UpdatedBy           UUID,
    Deleted             BOOLEAN DEFAULT FALSE,
    DeletedAt           TIMESTAMP,
    CONSTRAINT FK_USER_DEPARTMENT
        FOREIGN KEY (DepartmentID) REFERENCES DEPARTMENT (DepartmentID)
);

CREATE TABLE USER_ROLE
(
    UserID UUID NOT NULL,
    RoleID UUID NOT NULL,
    PRIMARY KEY (UserID, RoleID),
    CONSTRAINT FK_UR_USER FOREIGN KEY (UserID) REFERENCES USER_ACCOUNT (UserID),
    CONSTRAINT FK_UR_ROLE FOREIGN KEY (RoleID) REFERENCES ROLE (RoleID)
);

CREATE TABLE PASSWORD_HISTORY
(
    PasswordHistoryID UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    UserID             UUID NOT NULL,
    PasswordHash       TEXT NOT NULL,
    CreatedAt          TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT FK_PH_USER FOREIGN KEY (UserID) REFERENCES USER_ACCOUNT (UserID)
);

CREATE TABLE REFRESH_TOKEN
(
    RefreshTokenID UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    UserID         UUID NOT NULL,
    TokenHash      TEXT NOT NULL,
    ExpiresAt      TIMESTAMP NOT NULL,
    Revoked        BOOLEAN DEFAULT FALSE,
    CreatedAt      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT FK_RT_USER FOREIGN KEY (UserID) REFERENCES USER_ACCOUNT (UserID)
);

-- Deferred FK: STUDENT.UserID references USER_ACCOUNT (defined above), enabling
-- students to authenticate and receive notifications via their own login account.
ALTER TABLE STUDENT
    ADD CONSTRAINT FK_STUDENT_USER FOREIGN KEY (UserID) REFERENCES USER_ACCOUNT (UserID);

-- ============================================================
-- 7. CLEARANCE_SESSION
-- ============================================================
CREATE TABLE CLEARANCE_SESSION
(
    SessionID  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    CohortID   UUID NOT NULL,
    OpenDate   TIMESTAMP,
    CloseDate  TIMESTAMP,
    Status     VARCHAR(20) NOT NULL DEFAULT 'CLOSED',
    CreatedAt  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT FK_SESSION_COHORT FOREIGN KEY (CohortID) REFERENCES GRADUATION_COHORT (CohortID)
);

-- ============================================================
-- 8. WORKFLOW_DEFINITION / WORKFLOW_STEP
-- ============================================================
CREATE TABLE WORKFLOW_DEFINITION
(
    WorkflowID     UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    WorkflowName   VARCHAR(200) NOT NULL,
    Version        INTEGER NOT NULL,
    Status         VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    Active         BOOLEAN DEFAULT FALSE,
    PublishedDate  TIMESTAMP,
    CreatedAt      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CreatedBy      UUID,
    UNIQUE (WorkflowName, Version)
);

CREATE TABLE WORKFLOW_STEP
(
    StepID         UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    WorkflowID     UUID NOT NULL,
    DepartmentID   UUID NOT NULL,
    StepName       VARCHAR(200) NOT NULL,
    SequenceNo     INTEGER NOT NULL,
    ParallelGroup  INTEGER,
    Required       BOOLEAN DEFAULT TRUE,
    SLAHours       INTEGER NOT NULL DEFAULT 24,
    CONSTRAINT FK_WS_WORKFLOW FOREIGN KEY (WorkflowID) REFERENCES WORKFLOW_DEFINITION (WorkflowID),
    CONSTRAINT FK_WS_DEPARTMENT FOREIGN KEY (DepartmentID) REFERENCES DEPARTMENT (DepartmentID)
);

-- ============================================================
-- 9. CLEARANCE_REQUEST / WORKFLOW_INSTANCE / WORKFLOW_TASK / APPROVAL
-- ============================================================
CREATE TABLE CLEARANCE_REQUEST
(
    RequestID      UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    StudentID      UUID NOT NULL,
    CohortID       UUID NOT NULL,
    WorkflowID     UUID NOT NULL,
    RequestDate    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CurrentState   VARCHAR(50) NOT NULL DEFAULT 'DRAFT',
    Progress       INTEGER NOT NULL DEFAULT 0,
    Status         VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    CompletedDate  TIMESTAMP,
    CONSTRAINT FK_CR_STUDENT FOREIGN KEY (StudentID) REFERENCES STUDENT (StudentID),
    CONSTRAINT FK_CR_COHORT FOREIGN KEY (CohortID) REFERENCES GRADUATION_COHORT (CohortID),
    CONSTRAINT FK_CR_WORKFLOW FOREIGN KEY (WorkflowID) REFERENCES WORKFLOW_DEFINITION (WorkflowID),
    CONSTRAINT UQ_CR_STUDENT_COHORT_ACTIVE UNIQUE (StudentID, CohortID)
);

CREATE TABLE WORKFLOW_INSTANCE
(
    InstanceID     UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    WorkflowID     UUID NOT NULL,
    RequestID      UUID UNIQUE NOT NULL,
    CurrentStep    UUID,
    CurrentState   VARCHAR(50) NOT NULL DEFAULT 'DEPARTMENT_REVIEW',
    StartedAt      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CompletedAt    TIMESTAMP,
    CONSTRAINT FK_WI_WORKFLOW FOREIGN KEY (WorkflowID) REFERENCES WORKFLOW_DEFINITION (WorkflowID),
    CONSTRAINT FK_WI_REQUEST FOREIGN KEY (RequestID) REFERENCES CLEARANCE_REQUEST (RequestID)
);

CREATE TABLE WORKFLOW_TASK
(
    TaskID          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    InstanceID      UUID NOT NULL,
    StepID          UUID NOT NULL,
    AssignedUserID  UUID,
    Status          VARCHAR(30) NOT NULL DEFAULT 'CREATED',
    AssignedDate    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    StartedDate     TIMESTAMP,
    CompletedDate   TIMESTAMP,
    Remarks         TEXT,
    CONSTRAINT FK_TASK_INSTANCE FOREIGN KEY (InstanceID) REFERENCES WORKFLOW_INSTANCE (InstanceID),
    CONSTRAINT FK_TASK_STEP FOREIGN KEY (StepID) REFERENCES WORKFLOW_STEP (StepID),
    CONSTRAINT FK_TASK_USER FOREIGN KEY (AssignedUserID) REFERENCES USER_ACCOUNT (UserID)
);

CREATE TABLE APPROVAL
(
    ApprovalID    UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    TaskID        UUID UNIQUE NOT NULL,
    OfficerID     UUID NOT NULL,
    Decision      VARCHAR(20) NOT NULL,
    DecisionDate  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    Remarks       TEXT,
    CONSTRAINT FK_APPROVAL_TASK FOREIGN KEY (TaskID) REFERENCES WORKFLOW_TASK (TaskID),
    CONSTRAINT FK_APPROVAL_USER FOREIGN KEY (OfficerID) REFERENCES USER_ACCOUNT (UserID)
);

-- ============================================================
-- 10. FINANCE_BALANCE / IMPORT_BATCH
-- ============================================================
CREATE TABLE IMPORT_BATCH
(
    BatchID           UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    BatchType         VARCHAR(30) NOT NULL,
    FileName          VARCHAR(255),
    ImportedBy        UUID,
    ImportedDate      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    TotalRecords      INTEGER DEFAULT 0,
    SuccessfulRecords INTEGER DEFAULT 0,
    FailedRecords     INTEGER DEFAULT 0,
    CONSTRAINT FK_BATCH_USER FOREIGN KEY (ImportedBy) REFERENCES USER_ACCOUNT (UserID)
);

CREATE TABLE IMPORT_ERROR
(
    ImportErrorID UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    BatchID       UUID NOT NULL,
    RowNumber     INTEGER,
    ErrorMessage  TEXT,
    CONSTRAINT FK_IMPERR_BATCH FOREIGN KEY (BatchID) REFERENCES IMPORT_BATCH (BatchID)
);

CREATE TABLE FINANCE_BALANCE
(
    BalanceID           UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    StudentID           UUID NOT NULL,
    OutstandingBalance  NUMERIC(15, 2) NOT NULL DEFAULT 0,
    Currency            VARCHAR(10) NOT NULL DEFAULT 'KES',
    ImportedDate        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    BatchID             UUID,
    CONSTRAINT FK_FB_STUDENT FOREIGN KEY (StudentID) REFERENCES STUDENT (StudentID),
    CONSTRAINT FK_FB_BATCH FOREIGN KEY (BatchID) REFERENCES IMPORT_BATCH (BatchID),
    CONSTRAINT UQ_FB_STUDENT UNIQUE (StudentID)
);

-- ============================================================
-- 11. CERTIFICATE
-- ============================================================
CREATE TABLE CERTIFICATE
(
    CertificateID      UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    RequestID          UUID UNIQUE NOT NULL,
    CertificateNumber  VARCHAR(100) UNIQUE NOT NULL,
    GeneratedDate      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    GeneratedBy        UUID,
    QRCode             TEXT,
    PDFLocation        TEXT,
    CONSTRAINT FK_CERT_REQUEST FOREIGN KEY (RequestID) REFERENCES CLEARANCE_REQUEST (RequestID),
    CONSTRAINT FK_CERT_USER FOREIGN KEY (GeneratedBy) REFERENCES USER_ACCOUNT (UserID)
);

-- ============================================================
-- 12. NOTIFICATION
-- ============================================================
CREATE TABLE NOTIFICATION
(
    NotificationID  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    UserID          UUID NOT NULL,
    Subject         VARCHAR(250) NOT NULL,
    Message         TEXT NOT NULL,
    ReadStatus      BOOLEAN DEFAULT FALSE,
    SentDate        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT FK_NOTIFICATION_USER FOREIGN KEY (UserID) REFERENCES USER_ACCOUNT (UserID)
);

-- ============================================================
-- 13. AUDIT_LOG
-- ============================================================
CREATE TABLE AUDIT_LOG
(
    AuditID     UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    UserID      UUID,
    Module      VARCHAR(100),
    Action      VARCHAR(100) NOT NULL,
    EntityName  VARCHAR(100),
    RecordID    UUID,
    OldValue    JSONB,
    NewValue    JSONB,
    IPAddress   VARCHAR(100),
    UserAgent   TEXT,
    ActionDate  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT FK_AUDIT_USER FOREIGN KEY (UserID) REFERENCES USER_ACCOUNT (UserID)
);

-- ============================================================
-- 14. Performance Indexes
-- ============================================================
CREATE INDEX IDX_STUDENT_REGNO ON STUDENT (RegistrationNumber);
CREATE INDEX IDX_STUDENT_COHORT ON STUDENT (CohortID);
CREATE INDEX IDX_REQUEST_STATUS ON CLEARANCE_REQUEST (Status);
CREATE INDEX IDX_REQUEST_STUDENT ON CLEARANCE_REQUEST (StudentID);
CREATE INDEX IDX_TASK_ASSIGNED ON WORKFLOW_TASK (AssignedUserID);
CREATE INDEX IDX_TASK_STATUS ON WORKFLOW_TASK (Status);
CREATE INDEX IDX_TASK_INSTANCE ON WORKFLOW_TASK (InstanceID);
CREATE INDEX IDX_AUDIT_DATE ON AUDIT_LOG (ActionDate);
CREATE INDEX IDX_AUDIT_USER ON AUDIT_LOG (UserID);
CREATE INDEX IDX_FINANCE_STUDENT ON FINANCE_BALANCE (StudentID);
CREATE UNIQUE INDEX IDX_CERTIFICATE_NO ON CERTIFICATE (CertificateNumber);
CREATE INDEX IDX_NOTIFICATION_USER ON NOTIFICATION (UserID);
CREATE INDEX IDX_WORKFLOWSTEP_WORKFLOW ON WORKFLOW_STEP (WorkflowID);
