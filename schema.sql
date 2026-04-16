-- ============================================================
-- Bug Tracking System — Database Schema
-- MySQL 8.0+
-- Run: mysql -u root -p < schema.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS bug_tracker_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE bug_tracker_db;

-- ─── Developers ───────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS developers (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100)  NOT NULL,
    email           VARCHAR(150)  NOT NULL UNIQUE,
    team            VARCHAR(100),
    jira_account_id VARCHAR(100),
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ─── Audit Logs ──────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS audit_logs (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    bug_id        BIGINT,
    bug_title     VARCHAR(255),
    action        VARCHAR(50)  NOT NULL,
    performed_by  VARCHAR(150),
    old_value     VARCHAR(500),
    new_value     VARCHAR(500),
    details       VARCHAR(1000),
    created_at    DATETIME DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_audit_bug_id    (bug_id),
    INDEX idx_audit_action    (action),
    INDEX idx_audit_created_at(created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ─── Bugs ─────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS bugs (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    title           VARCHAR(255)  NOT NULL,
    description     TEXT,
    priority        ENUM('LOW','MEDIUM','HIGH','CRITICAL') NOT NULL DEFAULT 'MEDIUM',
    status          ENUM('OPEN','IN_PROGRESS','RESOLVED','CLOSED') NOT NULL DEFAULT 'OPEN',
    developer_id    BIGINT,
    jira_ticket_id  VARCHAR(50),
    jira_ticket_url VARCHAR(500),
    ai_suggestion   TEXT,
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_bugs_developer
        FOREIGN KEY (developer_id) REFERENCES developers(id)
        ON DELETE SET NULL,

    INDEX idx_status      (status),
    INDEX idx_priority    (priority),
    INDEX idx_developer   (developer_id),
    INDEX idx_jira_ticket (jira_ticket_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ─── Sample Data ──────────────────────────────────────────────────

INSERT INTO developers (name, email, team, jira_account_id) VALUES
('Alice Johnson',  'alice@example.com',  'Backend',  'jira-alice-001'),
('Bob Smith',      'bob@example.com',    'Frontend', 'jira-bob-002'),
('Carol Williams', 'carol@example.com',  'DevOps',   'jira-carol-003'),
('David Lee',      'david@example.com',  'Backend',  'jira-david-004');

INSERT INTO bugs (title, description, priority, status, developer_id, jira_ticket_id, ai_suggestion) VALUES
(
    'NullPointerException on user login',
    'When a user tries to log in with an account that has no profile image set, a NullPointerException is thrown in UserService.getProfileImage().',
    'CRITICAL',
    'OPEN',
    1,
    'BUG-1001',
    '💡 Suggested Fixes:\n• Check for null values before dereferencing. Use Optional<T> or add null guards.'
),
(
    'Dashboard loads slowly for large datasets',
    'The dashboard takes over 10 seconds to load when there are more than 500 bugs. The query fetches all records without pagination.',
    'HIGH',
    'IN_PROGRESS',
    2,
    'BUG-1002',
    '💡 Suggested Fixes:\n• Investigate query execution plans, add database indexes, enable caching, and review N+1 query problems.'
),
(
    'Email notifications not sent after assignment',
    'After assigning a bug to a developer, the email notification is not being dispatched. The SMTP logs show no outgoing connections.',
    'MEDIUM',
    'OPEN',
    NULL,
    'BUG-1003',
    '💡 Suggested Fixes:\n• Verify SMTP configuration and check spam filters.'
),
(
    'CSS layout broken on mobile screens',
    'The bug list table overflows horizontally on screens smaller than 480px, making the Actions column inaccessible.',
    'LOW',
    'RESOLVED',
    2,
    'BUG-1004',
    '💡 Suggested Fixes:\n• Validate CSS specificity, check for conflicting styles, and verify responsive breakpoints.'
),
(
    'Jira ticket not created on bug creation',
    'When a new bug is submitted through the API, the Jira ticket creation step silently fails. The bug is saved but jira_ticket_id remains null.',
    'HIGH',
    'OPEN',
    3,
    'BUG-1005',
    '💡 Suggested Fixes:\n• Verify API endpoint URL, request headers (Content-Type, Authorization), and check API documentation.'
);
