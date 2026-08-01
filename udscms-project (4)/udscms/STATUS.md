# UDSCMS Implementation Status

Read this first, every session. It tells you (or me, in a fresh
conversation) exactly what's done and what to ask for next, so we never
burn a session re-deriving scope. SCR-### IDs match UDSCMS-007 (UI &
Screen Specification) — keep them as-is so this stays cross-referenceable
against the design doc.

**Legend:** ✅ Done & wired in · 🟡 Backend done, frontend missing/placeholder · ⬜ Not started

## Backend (Spring Boot) — ✅ Complete (95-100%)

Authentication & JWT · RBAC · Administration (users/roles/schools/
departments/programmes) · Student & Graduation (cohorts/sessions) · Excel
Import (student + finance) · Workflow Engine (definitions/steps/instances/
tasks/approvals + transition rules) · Clearance · Department/Finance/
Registrar approval · Certificate generation (PDF+QR) · Notifications ·
Audit logging · Reporting. Docker, CI/CD, first-pass unit/integration
tests in place. **Don't touch unless something's broken** — if it is,
paste the stack trace as a scoped fix, not a rebuild request.

## Frontend Screens

| Module (SCR-#) | Page | Route | Nav | API Integration | Status |
|---|---|---|---|---|---|
| Login (SCR-001) | ✅ | ✅ | N/A | apiClient (inline) | Complete |
| Dashboard (SCR-002) | ✅ | ✅ | ✅ | apiClient (inline) | Complete |
| Clearance (SCR-003/004) | ✅ | ✅ | ✅ | apiClient (inline) | Complete |
| Department Queue (SCR-005/006) | ✅ | ✅ `/department` | ✅ | **departmentService.ts** | Complete |
| Finance Queue (SCR-007/008) | ✅ | ✅ `/finance` | ✅ | apiClient (inline) | Complete |
| Registrar Queue (SCR-009/010) | ✅ | ✅ `/registrar` | ✅ | apiClient (inline) | Complete |
| Student Import (SCR-017) | ✅ | ✅ `/imports/students` | ✅ | apiClient (inline) | Complete |
| Finance Import (SCR-018) | ✅ | ✅ `/imports/finance` | ✅ | apiClient (inline) | Complete |
| User Management (SCR-013) | ✅ | ✅ `/administration/users` | ✅ | apiClient (inline) | Complete |
| Audit Dashboard (SCR-020) | ✅ | ✅ `/audit` | ✅ | apiClient (inline) | Complete |
| User Profile (SCR-022) | ✅ | ✅ `/settings` | ✅ "My Profile" | **profileService.ts** | Complete |
| Notification Center (SCR-021) | ✅ | ✅ `/notifications` | ✅ + header badge | **notificationService.ts** | Complete |
| Administration Dashboard (SCR-012) | ✅ | ✅ `/administration` | ✅ | inline | Complete |
| Role Management (SCR-014) | ✅ | ✅ `/administration/roles` | ✅ | **roleService.ts** | Complete |
| Permission Management (SCR-014) | ✅ | ✅ `/administration/permissions` | ✅ | **permissionService.ts** | Complete |
| School Management (SCR-015) | ✅ | ✅ `/administration/schools` | ✅ | **organizationService.ts** | Complete |
| Department Management (SCR-015) | ✅ | ✅ `/administration/departments` | ✅ | **organizationService.ts** | Complete |
| Programme Management | ✅ | ✅ `/administration/programmes` | ✅ | **programmeService.ts** | Complete |
| User Management (SCR-013) | ✅ | ✅ `/administration/users` | ✅ | **userAdminService.ts** (refactored 2026-07-20) | Complete |

## Missing / Not Started

### SCR-016 Workflow Configuration — Phase 2 (step designer)
- Visual/form-based sequential + parallel step editor (add/edit/delete
  steps on a DRAFT workflow version)
- Backend for this already exists and is DTO-safe: `POST/PUT/DELETE
  /workflow-definitions/{id}/steps` and `/workflow-steps/{id}`
  (WorkflowConfigService.addStep/updateStep/deleteStep) — Phase 1 only
  built the read-only step viewer, not the editor
Status: Not Built — next up

## Recommended order

1. SCR-016 Phase 2 — the workflow step designer (add/edit/delete steps
   on a draft version); everything it needs on the backend already exists

## Backend additions made to support frontend work

- **GET /users/me** (`UserController` + `SecurityConfig`) — added 2026-07-19
  to support SCR-022. No self-service "view my own account" endpoint
  existed before; `/users/**` was Administrator-only and `/students/profile`
  only worked for the STUDENT role. This is a one-line security rule
  (`.requestMatchers("/users/me").authenticated()`, placed before the
  broader `/users/**` rule) plus one controller method reusing the existing
  `UserManagementService.getById`. No other endpoint or module touched.

## Architecture note: API service layer

Pattern established in `services/departmentService.ts` — isolated service
file per module, typed functions, one per endpoint, no request/response
wiring left inline in components (UDSCMS-012 Section 13).

**Still inline, not urgent, refactor opportunistically when that module
next comes up for other work:** Login, Dashboard, Clearance, Finance,
Registrar, Student Import, Finance Import, User Management, Audit
Dashboard. Don't batch-refactor all of these in one session — do it as a
byproduct of a scoped feature request on that module, same as Department
was.

- **Notification Center (SCR-021) backend reuse note**, 2026-07-19 — backend (entity, repository,
  service, controller) already existed in full from an earlier session and
  was reused unchanged, per the no-duplicate-classes rule: `Notification`
  entity, `NotificationRepository`, `NotificationService`,
  `NotificationController` all untouched. Only new frontend files
  (`types/notification.ts`, `services/notificationService.ts`,
  `pages/NotificationsPage.tsx`) plus wiring in `App.tsx` (route) and
  `AppLayout.tsx` (header bell now shows live unread count, polls every
  60s, click navigates to /notifications).

## Enterprise Administration Module (2026-07-20)

Full CRUD completed for User, Role, Permission, School, Department, and
Programme management — backend and frontend, following the exact patterns
already established (isolated service files, DTOs, pagination, search,
audit logging).

**Backend additions:**
- New DTOs: RoleRequest/Response, PermissionRequest/Response,
  SchoolRequest/Response, DepartmentResponse, ProgrammeResponse
- New services: RoleManagementService, PermissionManagementService
- Extended in place (same class/package, no renames): OrganizationService
  (added School CRUD + pagination/search, converted Department responses
  to DTOs), ProgrammeService (added pagination/search, converted to DTOs),
  RoleController (added full role + permission CRUD, was read-only before),
  OrganizationController, ProgrammeController
- Repository additions: search()/count() query methods on Role, Permission,
  School, Department, Programme, UserAccount — all additive, no existing
  method signatures changed or removed
- **Correctness fix**: Department/Programme list endpoints previously
  returned raw JPA entities with a lazy `@ManyToOne` association
  (School/Department respectively). Since `open-in-view: false`, this was
  a latent LazyInitializationException waiting to happen the first time
  Jackson tried to serialize that association outside a transaction. Fixed
  by introducing DepartmentResponse/ProgrammeResponse DTOs and marking the
  read methods `@Transactional(readOnly = true)`.
- Role/Permission deletion is a guarded hard delete (checks the entity
  isn't currently assigned to any user/role first) rather than a soft
  delete, because ROLE/PERMISSION have no soft-delete columns in the
  existing schema — adding them would require a Flyway migration, which
  was out of scope ("preserve existing database tables").
- No security config changes needed — `/roles/**`, `/permissions/**`,
  `/schools/**`, `/departments/**`, `/programmes/**` were already
  Administrator-only.

**Frontend additions:**
- New services: roleService.ts, permissionService.ts,
  organizationService.ts (Schools + Departments, matching the backend's
  combined OrganizationController), programmeService.ts, userAdminService.ts
- New pages: AdministrationDashboardPage, RoleManagementPage,
  PermissionManagementPage, SchoolManagementPage, DepartmentManagementPage
  (replaces the old placeholder), ProgrammeManagementPage
- New shared component: ConfirmDialog.tsx (delete/deactivate confirmations)
- UserManagementPage refactored to use userAdminService instead of inline
  apiClient calls, and gained real pagination (was previously a flat list)
- App.tsx / AppLayout.tsx updated: full Administration section in the nav,
  `/administration/departments` placeholder removed and replaced
- Workflow Configuration placeholder intentionally left untouched — out of
  scope for this pass, still tracked above under SCR-016

## Reporting Module (2026-07-27)

Completed REP-001..REP-005 end-to-end (UDSCMS-009 Section 12), replacing
the `/reports` placeholder with a real 5-tab ReportsPage.

**Backend:**
- New DTOs: ClearanceReportResponse, AuditSummaryResponse
- **Correctness fix**: `/reports/clearance` previously returned raw
  `ClearanceRequest` entities (lazy `student`/`cohort` associations,
  `open-in-view: false` — same latent-bug class fixed in the
  Administration module). Replaced with a JOIN FETCH repository query +
  DTO mapping inside a `@Transactional(readOnly = true)` service method.
- `/reports/clearance` gained real filtering (status, cohort, request
  date range), pagination, and sorting (standard `sort=field,dir` —
  removed the old hardcoded `ORDER BY` derived query that would have
  conflicted with dynamic sort).
- Added the previously-missing **REP-005 `/reports/audit`** endpoint
  (event totals, last-24h count, grouped by module) — the REST spec
  defined 5 report endpoints but only 4 existed.
- Repository additions only (ClearanceRequestRepository, AuditLogRepository):
  new `search`/`countGroupedByModule`/`countByActionDateAfter` methods,
  no existing method changed or removed.
- No security changes — `/reports/**` was already open to Registrar,
  Finance, Department, Administrator, and Auditor roles.

**Frontend:**
- New `types/reporting.ts`, `services/reportService.ts` (includes blob-based
  Excel download for the existing export endpoint)
- New `ReportsPage.tsx`: Overview / Clearance Report / Department
  Performance / Finance Summary / Audit Summary tabs, with working
  filters, pagination, and column sorting on the Clearance Report tab
- `/reports` placeholder replaced in `App.tsx`; nav item unchanged (already
  pointed at `/reports`)
- Cohort filter dropdown degrades gracefully (hides itself) for roles
  without access to the Graduation module's `/graduation-cohorts`
  endpoint (Finance Officer, Auditor) rather than erroring

## Schools Screen Hardening (2026-07-29)

SCR-013 Administration → Schools completed to full production spec
(previous Administration Module pass had it at a working-but-incomplete
state). Departments module untouched except one additive, read-only
guard method.

**Backend (Schools-scoped only):**
- Added missing `schoolName` uniqueness validation on create/update
  (previously only `schoolCode` was checked)
- `listSchools()` now excludes soft-deleted rows
  (`findByDeletedFalseOrderBySchoolNameAsc` — previously used bare
  `findAll()`, which would have resurfaced deleted schools in, e.g., the
  Department Management school dropdown)
- Added a real `DELETE /schools/{id}` (soft delete via the existing
  AuditableEntity deleted/deletedAt columns), separate from the existing
  `PATCH /schools/{id}/deactivate` status toggle — blocked while any
  non-deleted department references the school, regardless of that
  department's active/inactive status
- One minimal addition to `DepartmentRepository`
  (`existsBySchool_SchoolIdAndDeletedFalse`) — read-only guard query
  needed only for the School deletion check; no existing Department
  logic touched
- Confirmed `/schools/**` sort-by-column support (no hardcoded ORDER BY
  in the search query, so Pageable's `sort` param already applied
  correctly server-side)
- No security changes — `/schools/**` was already Administrator-only for
  all HTTP methods including DELETE

**Frontend (Schools-scoped only):**
- `SchoolManagementPage.tsx`: added a real Delete action (separate icon
  + ConfirmDialog from the existing Deactivate one, reusing the same
  shared `ConfirmDialog` component) and sortable column headers
  (Code/Name/Status) wired to the backend `sort` param
- `organizationService.ts`: added `deleteSchool`, added a `sort`
  parameter to `searchSchools`

## Workflow Configuration Phase 1 (2026-07-30)

SCR-016 Phase 1 complete: workflow definition list, create draft,
publish, clone, and a read-only expandable step viewer. Phase 2 (the
step designer itself — add/edit/delete steps through the UI) is the one
remaining item on the roadmap.

**Backend — same latent bug fixed a third time:**
`GET /workflow-definitions`, `GET /workflow-definitions/{id}`, and
`GET /workflow-definitions/{id}/steps` all returned raw JPA entities
(`WorkflowDefinition.steps` is a lazy `@OneToMany`;
`WorkflowStep.department` is a lazy `@ManyToOne`) with `open-in-view:
false` — the exact same class of bug already fixed in the Administration
and Reporting modules. Fixed the same way: `WorkflowDefinitionResponse` /
`WorkflowStepResponse` DTOs, and every read/mutation that returns data
now runs inside a transaction that fully populates the DTO (touching
`steps` and each step's `department`) before returning.

**Real bug fix, not just a lazy-loading fix:** `cloneVersion()` cloned a
workflow's steps into the database correctly, but never added the newly
created `WorkflowStep` objects to the in-memory `clone.getSteps()`
collection — so the entity object returned to the controller looked like
an empty draft even though N steps had actually been persisted. Fixed by
explicitly appending each cloned step to `clone.getSteps()` (same fix
applied to `addStep()`, which had the identical gap).

**Files changed:** `WorkflowDefinitionResponse.java`,
`WorkflowStepResponse.java` (new), `WorkflowConfigService.java`,
`WorkflowConfigController.java` (converted to DTOs — no endpoint
renamed, no route changed), `types/workflowConfig.ts`,
`services/workflowConfigService.ts`, `pages/WorkflowConfigurationPage.tsx`
(new), `App.tsx` (`/administration/workflow` placeholder replaced,
now-unused `PlaceholderPage` import removed to satisfy
`noUnusedLocals`). No security changes — `/workflow-definitions/**` and
`/workflow-steps/**` were already Administrator-only.

**Note for whoever picks up Phase 2 or any future module:** this lazy
loading + `open-in-view: false` combination has now caused the identical
bug three times (Administration, Reporting, Workflow Configuration).
Before wiring up any new list/detail endpoint, check whether the entity
being returned has any `@ManyToOne`/`@OneToMany` association — if so, it
needs a DTO, not a direct entity return.
