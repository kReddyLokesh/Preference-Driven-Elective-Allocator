-- =============================================================================
-- Cross-Department Elective & Seat Allocation Optimizer -- MySQL Schema
-- =============================================================================
-- Run with:  mysql -u root -p < schema.sql
-- =============================================================================

CREATE DATABASE IF NOT EXISTS elective_allocator
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE elective_allocator;

-- -----------------------------------------------------------------------------
-- users : covers STUDENT, FACULTY, ADMIN, HOD in one table
-- No cgpa, no prerequisites_met -- allocation is priority + availability only.
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(255)    NOT NULL,
    email       VARCHAR(255)    NOT NULL UNIQUE,
    password    VARCHAR(255)    NOT NULL,
    role        VARCHAR(20)     NOT NULL,
    department  VARCHAR(100),
    semester    INT,
    enabled     BOOLEAN         NOT NULL DEFAULT TRUE,
    created_at  DATETIME        NOT NULL,
    INDEX idx_user_email (email)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- electives : publishable by ADMIN or FACULTY.
-- department  = which dept owns this elective (e.g. CSE, ECE)
-- course_code = unique identifier (e.g. CS401)
-- oe_set      = which OE set this belongs to (e.g. OE-1, OE-2)
-- Students can rank electives across one or more OE sets.
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS electives (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    title       VARCHAR(255)    NOT NULL,
    description VARCHAR(2000),
    department  VARCHAR(100)    NOT NULL,
    course_code VARCHAR(50)     NOT NULL UNIQUE,
    oe_set        VARCHAR(50)     NOT NULL,
    elective_type VARCHAR(20)     NOT NULL DEFAULT 'OE',
    semester      INT             NOT NULL DEFAULT 5,
    capacity      INT             NOT NULL,
    faculty_id  BIGINT,
    created_by  BIGINT          NOT NULL,
    created_at  DATETIME        NOT NULL,
    FOREIGN KEY (faculty_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- quotas : department-level seat restrictions per elective
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS quotas (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    elective_id     BIGINT          NOT NULL,
    department      VARCHAR(100)    NOT NULL,
    max_seats       INT,
    max_percentage  INT,
    FOREIGN KEY (elective_id) REFERENCES electives(id) ON DELETE CASCADE,
    INDEX idx_quota_elective (elective_id)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- preferences : a student's ranked choices
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS preferences (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id  BIGINT          NOT NULL,
    elective_id BIGINT          NOT NULL,
    `rank`      INT             NOT NULL,
    submitted_at DATETIME       NOT NULL,
    FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (elective_id) REFERENCES electives(id) ON DELETE CASCADE,
    UNIQUE KEY uk_student_elective (student_id, elective_id),
    INDEX idx_pref_student (student_id),
    INDEX idx_pref_elective (elective_id)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- allocation_runs : one row per simulation or final engine run
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS allocation_runs (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    type                    VARCHAR(20)     NOT NULL,
    timestamp               DATETIME        NOT NULL,
    configuration_snapshot  LONGTEXT,
    triggered_by            BIGINT          NOT NULL,
    active                  BOOLEAN         NOT NULL DEFAULT FALSE,
    FOREIGN KEY (triggered_by) REFERENCES users(id)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- allocations : per-student outcome of a specific run
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS allocations (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    run_id      BIGINT          NOT NULL,
    student_id  BIGINT          NOT NULL,
    elective_id BIGINT,
    rank_received INT,
    status      VARCHAR(20)     NOT NULL,
    decided_at  DATETIME        NOT NULL,
    oe_set      VARCHAR(50),
    FOREIGN KEY (run_id) REFERENCES allocation_runs(id) ON DELETE CASCADE,
    FOREIGN KEY (student_id) REFERENCES users(id),
    FOREIGN KEY (elective_id) REFERENCES electives(id),
    INDEX idx_alloc_run (run_id),
    INDEX idx_alloc_student (student_id),
    INDEX idx_alloc_elective (elective_id)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- reallocation_offers : drop/waitlist cascade workflow
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS reallocation_offers (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    elective_id         BIGINT          NOT NULL,
    student_id          BIGINT          NOT NULL,
    offered_at          DATETIME        NOT NULL,
    response_deadline   DATETIME        NOT NULL,
    status              VARCHAR(20)     NOT NULL DEFAULT 'PENDING',
    responded_at        DATETIME,
    FOREIGN KEY (elective_id) REFERENCES electives(id) ON DELETE CASCADE,
    FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_offer_status (status),
    INDEX idx_offer_student (student_id)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- audit_logs : append-only action log
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_logs (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    action_type         VARCHAR(100)    NOT NULL,
    actor_id            BIGINT,
    target_entity_type  VARCHAR(50)     NOT NULL,
    target_entity_id    VARCHAR(50),
    timestamp           DATETIME        NOT NULL,
    details             LONGTEXT,
    FOREIGN KEY (actor_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_audit_target (target_entity_type, target_entity_id),
    INDEX idx_audit_actor (actor_id),
    INDEX idx_audit_timestamp (timestamp)
) ENGINE=InnoDB;
