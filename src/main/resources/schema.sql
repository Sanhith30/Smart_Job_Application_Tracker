-- ==============================================================
-- Smart Job Application Tracker — MySQL 8 Schema
-- Author  : Sanhith
-- Run     : mysql -u root -p < schema.sql
-- OR paste into MySQL Workbench / DBeaver
-- ==============================================================

-- Create the database (if not already created)
CREATE DATABASE IF NOT EXISTS jobtracker_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE jobtracker_db;

-- ==============================================================
-- TABLE: users
-- Stores registered user accounts.
-- password column holds BCrypt hashed passwords (never plaintext).
-- role column: 'USER' for now; extend to 'ADMIN' later.
-- ==============================================================
CREATE TABLE IF NOT EXISTS users (
    id          BIGINT          NOT NULL AUTO_INCREMENT,
    username    VARCHAR(50)     NOT NULL UNIQUE,
    email       VARCHAR(100)    NOT NULL UNIQUE,
    password    VARCHAR(255)    NOT NULL,           -- BCrypt hash
    role        VARCHAR(20)     NOT NULL DEFAULT 'USER',
    created_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
                                ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT chk_users_role CHECK (role IN ('USER', 'ADMIN'))
);

-- ==============================================================
-- TABLE: jobs
-- Core table — each row is one job application.
-- user_id: FK to users (a user owns many jobs — 1:N relationship).
-- status: ENUM restricts values at the DB level (extra safety net).
-- ai_feedback: stores the Claude API response (TEXT for long strings).
-- ==============================================================
CREATE TABLE IF NOT EXISTS jobs (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    user_id         BIGINT          NOT NULL,
    company         VARCHAR(150)    NOT NULL,
    role            VARCHAR(150)    NOT NULL,
    status          ENUM(
                        'APPLIED',
                        'INTERVIEW',
                        'OFFER',
                        'REJECTED'
                    )               NOT NULL DEFAULT 'APPLIED',
    applied_date    DATE            NOT NULL,
    notes           TEXT,                           -- optional free-text notes
    ai_feedback     TEXT,                           -- stores Claude API response
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
                                    ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_jobs PRIMARY KEY (id),

    -- Foreign key: deleting a user cascades to delete their jobs
    CONSTRAINT fk_jobs_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
);

-- ==============================================================
-- INDEXES
-- Add indexes on columns used in WHERE / JOIN clauses for performance.
-- ==============================================================

-- Filter jobs by user (GET /api/jobs → WHERE user_id = ?)
CREATE INDEX idx_jobs_user_id ON jobs(user_id);

-- Filter jobs by status (e.g., dashboard filters)
CREATE INDEX idx_jobs_status ON jobs(status);

-- Look up user by username (login flow)
CREATE INDEX idx_users_username ON users(username);

-- Look up user by email (registration uniqueness check)
CREATE INDEX idx_users_email ON users(email);

-- ==============================================================
-- SAMPLE SEED DATA (for local development / manual testing)
-- Password for both users is: "password123" (BCrypt hashed)
-- Generate your own hash at: https://bcrypt-generator.com/
-- ==============================================================

-- Insert a test user
INSERT INTO users (username, email, password, role)
VALUES (
    'sanhith',
    'sanhith@example.com',
    '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',  -- password123
    'USER'
);

-- Insert sample job applications for the test user
INSERT INTO jobs (user_id, company, role, status, applied_date, notes)
VALUES
    (1, 'Google', 'Software Engineer', 'INTERVIEW', '2025-05-01',
     'Had phone screen. Coding round next week.'),
    (1, 'Amazon', 'Backend Developer', 'APPLIED', '2025-05-05',
     'Applied via LinkedIn. Waiting for HR callback.'),
    (1, 'Stripe', 'Java Developer', 'OFFER', '2025-04-20',
     'Received offer letter. Package: 18 LPA. Decision by May 15.'),
    (1, 'Infosys', 'Associate Developer', 'REJECTED', '2025-04-10',
     'Got rejection email. Feedback: need more DSA practice.');

-- ==============================================================
-- VERIFICATION QUERIES (run these to confirm schema is correct)
-- ==============================================================

-- Show all tables
-- SHOW TABLES;

-- Describe table structure
-- DESCRIBE users;
-- DESCRIBE jobs;

-- Verify sample data
-- SELECT u.username, j.company, j.role, j.status, j.applied_date
-- FROM users u
-- INNER JOIN jobs j ON u.id = j.user_id
-- ORDER BY j.applied_date DESC;
