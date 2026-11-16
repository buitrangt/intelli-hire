CREATE TABLE resume_educations (
    id          VARCHAR(36)              PRIMARY KEY,
    resume_id   VARCHAR(36)              NOT NULL,
    school      VARCHAR(255)             NOT NULL,
    degree      VARCHAR(255),
    field       VARCHAR(255),
    start_year  INTEGER,
    end_year    INTEGER,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by  VARCHAR(64),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_by  VARCHAR(64),
    CONSTRAINT fk_resume_educations_resume FOREIGN KEY (resume_id) REFERENCES resumes (id)
);