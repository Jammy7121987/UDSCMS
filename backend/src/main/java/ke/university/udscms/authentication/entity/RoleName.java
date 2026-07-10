package ke.university.udscms.authentication.entity;

/**
 * Canonical role names, matching the seed data in V2__seed_reference_data.sql
 * and the role catalogue in UDSCMS-003 Section 3 / UDSCMS-013 Section 6.
 */
public enum RoleName {
    STUDENT,
    DEPARTMENT_OFFICER,
    FINANCE_OFFICER,
    REGISTRAR,
    ADMINISTRATOR,
    INTERNAL_AUDITOR
}
