-- Collapses the spec's V1-V5 catalogue history (nothing was deployed before this service existed).

-- datastore-class: raw reason="self-hosted Postgres; tiny admin-managed catalogue, not an event stream"
CREATE TABLE difficulty_levels (
    id              VARCHAR(36)              PRIMARY KEY,
    name            VARCHAR(50)              NOT NULL,
    weight          INTEGER                  NOT NULL,
    description     VARCHAR(255),
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by      VARCHAR(100),
    last_updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    last_updated_by VARCHAR(100),
    CONSTRAINT uq_difficulty_levels_name UNIQUE (name)
);

-- datastore-class: raw reason="self-hosted Postgres; admin-managed topic tree, not an event stream"
CREATE TABLE topics (
    id              VARCHAR(36)              PRIMARY KEY,
    name            VARCHAR(150)             NOT NULL,
    description     TEXT,
    parent_id       VARCHAR(36),
    "order"         INTEGER                  NOT NULL DEFAULT 0,
    is_active       BOOLEAN                  NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by      VARCHAR(100),
    last_updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    last_updated_by VARCHAR(100),
    CONSTRAINT fk_topics_parent FOREIGN KEY (parent_id) REFERENCES topics (id) ON DELETE SET NULL
);

CREATE INDEX idx_topics_parent ON topics (parent_id);

-- datastore-class: raw reason="self-hosted Postgres; small admin-managed tag list, not an event stream"
CREATE TABLE tags (
    id              VARCHAR(36)              PRIMARY KEY,
    name            VARCHAR(100)             NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by      VARCHAR(100),
    last_updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    last_updated_by VARCHAR(100),
    CONSTRAINT uq_tags_name UNIQUE (name)
);

-- "java" and "Java" are the same tag.
CREATE UNIQUE INDEX uq_tags_name_lower ON tags (lower(name));

INSERT INTO difficulty_levels (id, name, weight, description, created_at, created_by, last_updated_at, last_updated_by) VALUES
    ('00000000-0000-0000-0000-000000000001', 'EASY',   1, 'Fundamentals, definitions, simple usage', now(), 'SYSTEM', now(), 'SYSTEM'),
    ('00000000-0000-0000-0000-000000000002', 'MEDIUM', 2, 'Applied knowledge and trade-offs',        now(), 'SYSTEM', now(), 'SYSTEM'),
    ('00000000-0000-0000-0000-000000000003', 'HARD',   3, 'Deep internals, design and edge cases',   now(), 'SYSTEM', now(), 'SYSTEM');

INSERT INTO topics (id, name, description, parent_id, "order", is_active, created_at, created_by, last_updated_at, last_updated_by) VALUES
    ('10000000-0000-0000-0000-000000000001', 'Programming', 'General programming', NULL, 1, TRUE, now(), 'SYSTEM', now(), 'SYSTEM'),
    ('10000000-0000-0000-0000-000000000002', 'Java', 'Java language and JVM', '10000000-0000-0000-0000-000000000001', 1, TRUE, now(), 'SYSTEM', now(), 'SYSTEM'),
    ('10000000-0000-0000-0000-000000000003', 'Spring Boot', 'Spring Boot and the Spring ecosystem', '10000000-0000-0000-0000-000000000001', 2, TRUE, now(), 'SYSTEM', now(), 'SYSTEM'),
    ('10000000-0000-0000-0000-000000000004', 'Database', 'SQL and relational databases', NULL, 2, TRUE, now(), 'SYSTEM', now(), 'SYSTEM'),
    ('10000000-0000-0000-0000-000000000005', 'Behavioral', 'Teamwork, communication, ownership', NULL, 3, TRUE, now(), 'SYSTEM', now(), 'SYSTEM');

INSERT INTO tags (id, name, created_at, created_by, last_updated_at, last_updated_by) VALUES
    ('20000000-0000-0000-0000-000000000001', 'oop',         now(), 'SYSTEM', now(), 'SYSTEM'),
    ('20000000-0000-0000-0000-000000000002', 'concurrency', now(), 'SYSTEM', now(), 'SYSTEM'),
    ('20000000-0000-0000-0000-000000000003', 'sql',         now(), 'SYSTEM', now(), 'SYSTEM'),
    ('20000000-0000-0000-0000-000000000004', 'teamwork',    now(), 'SYSTEM', now(), 'SYSTEM');
