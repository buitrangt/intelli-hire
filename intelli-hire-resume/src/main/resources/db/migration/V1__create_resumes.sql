CREATE TABLE resumes (
    id          VARCHAR(36)              PRIMARY KEY,
    user_id     VARCHAR(64)              NOT NULL,
    title       VARCHAR(255)             NOT NULL,
    status      VARCHAR(20)              NOT NULL DEFAULT 'UPLOADED',
    is_active   BOOLEAN                  NOT NULL DEFAULT TRUE,
    raw_text    TEXT,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by  VARCHAR(64),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_by  VARCHAR(64),
    CONSTRAINT uq_resumes_user_title UNIQUE (user_id, title)
);

CREATE INDEX idx_resumes_user_id ON resumes (user_id);