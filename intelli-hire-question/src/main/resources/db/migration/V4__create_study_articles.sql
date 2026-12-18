-- Reference reading per topic / difficulty (spec V1 + V3 default is_active).

-- datastore-class: raw reason="self-hosted Postgres; admin-curated article links, not an event stream"
CREATE TABLE study_articles (
    id              VARCHAR(36)              PRIMARY KEY,
    topic_id        VARCHAR(36)              NOT NULL,
    difficulty_id   VARCHAR(36),
    title           VARCHAR(255)             NOT NULL,
    url             VARCHAR(1000)            NOT NULL,
    source          VARCHAR(100),
    is_active       BOOLEAN                  NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by      VARCHAR(100),
    last_updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    last_updated_by VARCHAR(100),
    CONSTRAINT fk_study_articles_topic FOREIGN KEY (topic_id) REFERENCES topics (id),
    CONSTRAINT fk_study_articles_difficulty FOREIGN KEY (difficulty_id) REFERENCES difficulty_levels (id)
);

CREATE INDEX idx_study_articles_topic_active ON study_articles (topic_id, is_active);
CREATE INDEX idx_study_articles_difficulty ON study_articles (difficulty_id);
