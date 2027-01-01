-- =====================================================================
-- V1: initial ResolveIT schema
-- Flyway runs this file once, in order, on every fresh database.
-- NEVER edit this file after it has run somewhere. Add V3__..., V4__... instead.
-- =====================================================================

-- ---------- users ----------------------------------------------------
CREATE TABLE users (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email          VARCHAR(254) NOT NULL,
    full_name      VARCHAR(100) NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,            -- BCrypt hash, never the password
    role           VARCHAR(20)  NOT NULL,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_email_lowercase CHECK (email = lower(email)),
    CONSTRAINT ck_users_role CHECK (role IN ('EMPLOYEE', 'AGENT', 'ADMIN'))
);

-- ---------- incident_categories --------------------------------------
-- "kind" is the stable type the classification rules look at.
-- Admins can add categories (e.g. "Printers") and pick which kind they are.
CREATE TABLE incident_categories (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name         VARCHAR(50)  NOT NULL,
    description  VARCHAR(255),
    kind         VARCHAR(30)  NOT NULL,
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_incident_categories_name UNIQUE (name),
    CONSTRAINT ck_incident_categories_kind CHECK (kind IN
        ('HARDWARE', 'SOFTWARE', 'NETWORK', 'ACCOUNT_ACCESS', 'SECURITY', 'SYSTEM_OUTAGE', 'OTHER'))
);

-- ---------- incidents -------------------------------------------------
CREATE TABLE incidents (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title                VARCHAR(120) NOT NULL,
    description          TEXT         NOT NULL,
    category_id          BIGINT       NOT NULL REFERENCES incident_categories (id),
    severity             VARCHAR(20)  NOT NULL,
    impact_scope         VARCHAR(20)  NOT NULL,
    status               VARCHAR(20)  NOT NULL,
    priority             VARCHAR(20)  NOT NULL,
    priority_rank        SMALLINT     NOT NULL,          -- 1 = CRITICAL ... 4 = LOW, for sorting
    priority_source      VARCHAR(20)  NOT NULL,          -- ENGINE or MANUAL
    engine_priority      VARCHAR(20)  NOT NULL,          -- what the engine originally suggested
    classification_rule  VARCHAR(50)  NOT NULL,          -- which rule produced engine_priority
    reporter_id          BIGINT       NOT NULL REFERENCES users (id),
    assignee_id          BIGINT                REFERENCES users (id),
    resolution_note      TEXT,
    created_at           TIMESTAMPTZ  NOT NULL,
    updated_at           TIMESTAMPTZ  NOT NULL,
    resolved_at          TIMESTAMPTZ,
    closed_at            TIMESTAMPTZ,
    version              BIGINT       NOT NULL DEFAULT 0, -- optimistic locking
    CONSTRAINT ck_incidents_severity CHECK (severity IN ('MINOR', 'MAJOR', 'BLOCKING')),
    CONSTRAINT ck_incidents_scope CHECK (impact_scope IN ('JUST_ME', 'MY_TEAM', 'MULTIPLE_TEAMS', 'WHOLE_COMPANY')),
    CONSTRAINT ck_incidents_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'PENDING', 'RESOLVED', 'CLOSED')),
    CONSTRAINT ck_incidents_priority CHECK (priority IN ('CRITICAL', 'HIGH', 'MEDIUM', 'LOW')),
    CONSTRAINT ck_incidents_engine_priority CHECK (engine_priority IN ('CRITICAL', 'HIGH', 'MEDIUM', 'LOW')),
    CONSTRAINT ck_incidents_priority_rank CHECK (priority_rank BETWEEN 1 AND 4),
    CONSTRAINT ck_incidents_priority_source CHECK (priority_source IN ('ENGINE', 'MANUAL')),
    CONSTRAINT ck_incidents_resolved_has_note CHECK (status NOT IN ('RESOLVED') OR resolution_note IS NOT NULL)
);

-- Indexes speed up the filters and sorts the app actually uses.
CREATE INDEX ix_incidents_reporter   ON incidents (reporter_id);
CREATE INDEX ix_incidents_assignee   ON incidents (assignee_id);
CREATE INDEX ix_incidents_status     ON incidents (status);
CREATE INDEX ix_incidents_priority   ON incidents (priority_rank);
CREATE INDEX ix_incidents_category   ON incidents (category_id);
CREATE INDEX ix_incidents_created_at ON incidents (created_at);
CREATE INDEX ix_incidents_resolved_at ON incidents (resolved_at);

-- ---------- incident_comments -----------------------------------------
-- internal = TRUE means agents/admins only. The API never sends these to employees.
CREATE TABLE incident_comments (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    incident_id  BIGINT      NOT NULL REFERENCES incidents (id),
    author_id    BIGINT      NOT NULL REFERENCES users (id),
    body         TEXT        NOT NULL,
    internal     BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_incident_comments_incident ON incident_comments (incident_id, created_at);

-- ---------- incident_history (append-only audit log) ------------------
CREATE TABLE incident_history (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    incident_id  BIGINT      NOT NULL REFERENCES incidents (id),
    actor_id     BIGINT      NOT NULL REFERENCES users (id),
    event_type   VARCHAR(30) NOT NULL,
    field_name   VARCHAR(30),
    old_value    VARCHAR(255),
    new_value    VARCHAR(255),
    reason       TEXT,
    internal     BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_incident_history_event CHECK (event_type IN
        ('CREATED', 'STATUS_CHANGED', 'PRIORITY_CHANGED', 'ASSIGNMENT_CHANGED', 'RESOLUTION_ADDED'))
);
CREATE INDEX ix_incident_history_incident ON incident_history (incident_id, id);
