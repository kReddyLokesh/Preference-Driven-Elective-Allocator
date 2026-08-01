-- =============================================================================
-- Seed data for local development / demoing.
-- Run AFTER schema.sql:  mysql -u root -p elective_allocator < seed.sql
--
-- Every password is the bcrypt hash for "password123".
-- Multi-semester, OE and PE sets are seeded to demonstrate targeted allocation runs.
-- =============================================================================

USE elective_allocator;

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE audit_logs;
TRUNCATE TABLE reallocation_offers;
TRUNCATE TABLE allocations;
TRUNCATE TABLE allocation_runs;
TRUNCATE TABLE preferences;
TRUNCATE TABLE quotas;
TRUNCATE TABLE electives;
TRUNCATE TABLE users;
SET FOREIGN_KEY_CHECKS = 1;

-- -----------------------------------------------------------------------------
-- Users: 1 admin, 1 HOD, 3 faculty, 8 students across CSE/ECE/MECH and Sem 5/6
-- -----------------------------------------------------------------------------
INSERT INTO users (name, email, password, role, department, semester, enabled, created_at) VALUES
('Admin User',   'admin@college.edu',  '$2b$10$cju0HxEB9SDDYgEOmloHou8J0h17MxXYj/7DbubgWzKbViyOWlLMW', 'ADMIN',   NULL,   NULL, TRUE, NOW()),
('Dr. Rao',      'hod@college.edu',    '$2b$10$cju0HxEB9SDDYgEOmloHou8J0h17MxXYj/7DbubgWzKbViyOWlLMW', 'HOD',     'CSE',  NULL, TRUE, NOW()),
('Prof. Sharma', 'sharma@college.edu', '$2b$10$cju0HxEB9SDDYgEOmloHou8J0h17MxXYj/7DbubgWzKbViyOWlLMW', 'FACULTY', 'CSE',  NULL, TRUE, NOW()),
('Prof. Iyer',   'iyer@college.edu',   '$2b$10$cju0HxEB9SDDYgEOmloHou8J0h17MxXYj/7DbubgWzKbViyOWlLMW', 'FACULTY', 'ECE',  NULL, TRUE, NOW()),
('Prof. Nair',   'nair@college.edu',   '$2b$10$cju0HxEB9SDDYgEOmloHou8J0h17MxXYj/7DbubgWzKbViyOWlLMW', 'FACULTY', 'MECH', NULL, TRUE, NOW()),
('Aisha Khan',   'aisha@college.edu',  '$2b$10$cju0HxEB9SDDYgEOmloHou8J0h17MxXYj/7DbubgWzKbViyOWlLMW', 'STUDENT', 'CSE',  5,    TRUE, NOW()),
('Rohan Verma',  'rohan@college.edu',  '$2b$10$cju0HxEB9SDDYgEOmloHou8J0h17MxXYj/7DbubgWzKbViyOWlLMW', 'STUDENT', 'CSE',  5,    TRUE, NOW()),
('Priya Menon',  'priya@college.edu',  '$2b$10$cju0HxEB9SDDYgEOmloHou8J0h17MxXYj/7DbubgWzKbViyOWlLMW', 'STUDENT', 'CSE',  5,    TRUE, NOW()),
('Karan Gupta',  'karan@college.edu',  '$2b$10$cju0HxEB9SDDYgEOmloHou8J0h17MxXYj/7DbubgWzKbViyOWlLMW', 'STUDENT', 'ECE',  5,    TRUE, NOW()),
('Sneha Reddy',  'sneha@college.edu',  '$2b$10$cju0HxEB9SDDYgEOmloHou8J0h17MxXYj/7DbubgWzKbViyOWlLMW', 'STUDENT', 'ECE',  5,    TRUE, NOW()),
('Vikram Singh', 'vikram@college.edu', '$2b$10$cju0HxEB9SDDYgEOmloHou8J0h17MxXYj/7DbubgWzKbViyOWlLMW', 'STUDENT', 'ECE',  5,    TRUE, NOW()),
('Ananya Das',   'ananya@college.edu', '$2b$10$cju0HxEB9SDDYgEOmloHou8J0h17MxXYj/7DbubgWzKbViyOWlLMW', 'STUDENT', 'MECH', 6,    TRUE, NOW()),
('Farhan Ali',   'farhan@college.edu', '$2b$10$cju0HxEB9SDDYgEOmloHou8J0h17MxXYj/7DbubgWzKbViyOWlLMW', 'STUDENT', 'MECH', 6,    TRUE, NOW());

-- -----------------------------------------------------------------------------
-- Electives: Sem 5 OE-1, Sem 5 PE-1, Sem 6 PE-1
-- -----------------------------------------------------------------------------
INSERT INTO electives (title, description, department, course_code, oe_set, elective_type, semester, capacity, faculty_id, created_by, created_at) VALUES
('Machine Learning',      'Intro to supervised and unsupervised learning', 'CSE',  'CS401', 'OE-1', 'OE', 5, 2,
    (SELECT id FROM users WHERE email = 'sharma@college.edu'),
    (SELECT id FROM users WHERE email = 'sharma@college.edu'),
    NOW()),
('Embedded Systems',      'Microcontroller programming and IoT',           'ECE',  'EC401', 'OE-1', 'OE', 5, 4,
    (SELECT id FROM users WHERE email = 'iyer@college.edu'),
    (SELECT id FROM users WHERE email = 'iyer@college.edu'),
    NOW()),
('Robotics Fundamentals', 'Kinematics, control, and sensor fusion',        'MECH', 'ME401', 'PE-1', 'PE', 5, 3,
    (SELECT id FROM users WHERE email = 'nair@college.edu'),
    (SELECT id FROM users WHERE email = 'admin@college.edu'),
    NOW()),
('Cloud Computing',       'AWS, Azure, and distributed systems basics',    'CSE',  'CS402', 'PE-1', 'PE', 6, 3,
    (SELECT id FROM users WHERE email = 'sharma@college.edu'),
    (SELECT id FROM users WHERE email = 'sharma@college.edu'),
    NOW());

-- -----------------------------------------------------------------------------
-- Preferences: students rank electives.
-- -----------------------------------------------------------------------------

-- Karan submits FIRST (09:00)
INSERT INTO preferences (student_id, elective_id, `rank`, submitted_at)
SELECT (SELECT id FROM users WHERE email='karan@college.edu'), id, 1, '2026-01-01 09:00:00' FROM electives WHERE course_code='CS401';
INSERT INTO preferences (student_id, elective_id, `rank`, submitted_at)
SELECT (SELECT id FROM users WHERE email='karan@college.edu'), id, 2, '2026-01-01 09:00:00' FROM electives WHERE course_code='EC401';
INSERT INTO preferences (student_id, elective_id, `rank`, submitted_at)
SELECT (SELECT id FROM users WHERE email='karan@college.edu'), id, 3, '2026-01-01 09:00:00' FROM electives WHERE course_code='ME401';

-- Aisha submits SECOND (09:05)
INSERT INTO preferences (student_id, elective_id, `rank`, submitted_at)
SELECT (SELECT id FROM users WHERE email='aisha@college.edu'), id, 1, '2026-01-01 09:05:00' FROM electives WHERE course_code='CS401';
INSERT INTO preferences (student_id, elective_id, `rank`, submitted_at)
SELECT (SELECT id FROM users WHERE email='aisha@college.edu'), id, 2, '2026-01-01 09:05:00' FROM electives WHERE course_code='EC401';

-- Rohan submits THIRD (09:10)
INSERT INTO preferences (student_id, elective_id, `rank`, submitted_at)
SELECT (SELECT id FROM users WHERE email='rohan@college.edu'), id, 1, '2026-01-01 09:10:00' FROM electives WHERE course_code='CS401';
INSERT INTO preferences (student_id, elective_id, `rank`, submitted_at)
SELECT (SELECT id FROM users WHERE email='rohan@college.edu'), id, 2, '2026-01-01 09:10:00' FROM electives WHERE course_code='EC401';

-- Priya submits FOURTH (09:15)
INSERT INTO preferences (student_id, elective_id, `rank`, submitted_at)
SELECT (SELECT id FROM users WHERE email='priya@college.edu'), id, 1, '2026-01-01 09:15:00' FROM electives WHERE course_code='EC401';
INSERT INTO preferences (student_id, elective_id, `rank`, submitted_at)
SELECT (SELECT id FROM users WHERE email='priya@college.edu'), id, 2, '2026-01-01 09:15:00' FROM electives WHERE course_code='CS401';

-- Sneha submits FIFTH (09:20)
INSERT INTO preferences (student_id, elective_id, `rank`, submitted_at)
SELECT (SELECT id FROM users WHERE email='sneha@college.edu'), id, 1, '2026-01-01 09:20:00' FROM electives WHERE course_code='CS401';
INSERT INTO preferences (student_id, elective_id, `rank`, submitted_at)
SELECT (SELECT id FROM users WHERE email='sneha@college.edu'), id, 2, '2026-01-01 09:20:00' FROM electives WHERE course_code='EC401';

-- Vikram submits SIXTH (09:25)
INSERT INTO preferences (student_id, elective_id, `rank`, submitted_at)
SELECT (SELECT id FROM users WHERE email='vikram@college.edu'), id, 1, '2026-01-01 09:25:00' FROM electives WHERE course_code='EC401';
INSERT INTO preferences (student_id, elective_id, `rank`, submitted_at)
SELECT (SELECT id FROM users WHERE email='vikram@college.edu'), id, 2, '2026-01-01 09:25:00' FROM electives WHERE course_code='CS401';

-- Ananya submits (Sem 6)
INSERT INTO preferences (student_id, elective_id, `rank`, submitted_at)
SELECT (SELECT id FROM users WHERE email='ananya@college.edu'), id, 1, '2026-01-01 09:30:00' FROM electives WHERE course_code='CS402';

-- Farhan submits (Sem 6)
INSERT INTO preferences (student_id, elective_id, `rank`, submitted_at)
SELECT (SELECT id FROM users WHERE email='farhan@college.edu'), id, 1, '2026-01-01 09:35:00' FROM electives WHERE course_code='CS402';
