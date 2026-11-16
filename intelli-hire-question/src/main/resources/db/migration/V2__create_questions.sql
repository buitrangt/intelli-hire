-- Questions, rubrics and their tags, including the spec's V2 (rubrics.is_active), V4 (index) and
-- V6 (moderation columns) changes. New questions default to PENDING here AND in the entity.

-- datastore-class: raw reason="self-hosted Postgres; curated question bank rows, not an event stream"
CREATE TABLE questions (
    id               VARCHAR(36)              PRIMARY KEY,
    topic_id         VARCHAR(36)              NOT NULL,
    difficulty_id    VARCHAR(36)              NOT NULL,
    question_text    TEXT                     NOT NULL,
    question_type    VARCHAR(20)              NOT NULL,
    is_active        BOOLEAN                  NOT NULL DEFAULT TRUE,
    status           VARCHAR(20)              NOT NULL DEFAULT 'PENDING',
    submitted_by     VARCHAR(100),
    submitted_by_id  VARCHAR(64),
    rejection_reason TEXT,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by       VARCHAR(100),
    last_updated_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    last_updated_by  VARCHAR(100),
    CONSTRAINT fk_questions_topic FOREIGN KEY (topic_id) REFERENCES topics (id),
    CONSTRAINT fk_questions_difficulty FOREIGN KEY (difficulty_id) REFERENCES difficulty_levels (id),
    CONSTRAINT ck_questions_type CHECK (question_type IN ('technical', 'behavioral', 'coding')),
    CONSTRAINT ck_questions_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'ARCHIVED'))
);

CREATE INDEX idx_questions_topic_active ON questions (topic_id, is_active);
CREATE INDEX idx_questions_difficulty ON questions (difficulty_id);
CREATE INDEX idx_questions_status_active ON questions (status, is_active);
CREATE INDEX idx_questions_submitted_by_id ON questions (submitted_by_id);

-- datastore-class: raw reason="self-hosted Postgres; one grading rubric per question, not an event stream"
CREATE TABLE rubrics (
    id               VARCHAR(36)              PRIMARY KEY,
    question_id      VARCHAR(36)              NOT NULL,
    criteria         TEXT                     NOT NULL,
    keywords         JSONB,
    common_mistakes  JSONB,
    hints            JSONB,
    example_answer   TEXT,
    max_score        INTEGER                  NOT NULL DEFAULT 10,
    is_active        BOOLEAN                  NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by       VARCHAR(100),
    last_updated_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    last_updated_by  VARCHAR(100),
    CONSTRAINT fk_rubrics_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE CASCADE,
    CONSTRAINT uq_rubrics_question UNIQUE (question_id),
    CONSTRAINT ck_rubrics_max_score CHECK (max_score BETWEEN 1 AND 100)
);

-- datastore-class: raw reason="self-hosted Postgres; question-tag join rows, not an event stream"
CREATE TABLE question_tags (
    question_id VARCHAR(36) NOT NULL,
    tag_id      VARCHAR(36) NOT NULL,
    CONSTRAINT pk_question_tags PRIMARY KEY (question_id, tag_id),
    CONSTRAINT fk_question_tags_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE CASCADE,
    CONSTRAINT fk_question_tags_tag FOREIGN KEY (tag_id) REFERENCES tags (id) ON DELETE CASCADE
);

CREATE INDEX idx_question_tags_tag ON question_tags (tag_id);
