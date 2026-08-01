package com.eaoptimizer.backend.enums;

/**
 * User roles per SRS section 2.2 (User Classes) and section 8 (Roles and Permissions).
 * HOD is included as the "optional" senior-stakeholder role with read-only
 * summary/audit access.
 */
public enum Role {
    STUDENT,
    FACULTY,
    ADMIN,
    HOD
}
