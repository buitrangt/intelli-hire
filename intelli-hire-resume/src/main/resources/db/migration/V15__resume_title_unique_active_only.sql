-- A soft-deleted CV (is_active = false) must not block a new CV with the same title.
ALTER TABLE resumes DROP CONSTRAINT uq_resumes_user_title;

CREATE UNIQUE INDEX uq_resumes_user_title_active
    ON resumes (user_id, title)
    WHERE is_active = TRUE;
