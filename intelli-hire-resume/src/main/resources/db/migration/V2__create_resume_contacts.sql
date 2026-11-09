CREATE TABLE resume_contacts (
    id            VARCHAR(36)              PRIMARY KEY,
    resume_id     VARCHAR(36)              NOT NULL,
    full_name     VARCHAR(255),
    email         VARCHAR(255),
    phone         VARCHAR(30),
    location      VARCHAR(255),
    linkedin_url  VARCHAR(500),
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by    VARCHAR(64),
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_by    VARCHAR(64),
    CONSTRAINT uq_resume_contacts_resume UNIQUE (resume_id),
    CONSTRAINT fk_resume_contacts_resume FOREIGN KEY (resume_id) REFERENCES resumes (id)
);
