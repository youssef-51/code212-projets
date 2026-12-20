CREATE TABLE submissions (
    id             BIGSERIAL PRIMARY KEY,
    project        VARCHAR(100) NOT NULL,
    version_label  VARCHAR(20)  NOT NULL,
    commit_sha     CHAR(40)     NOT NULL,
    status         VARCHAR(20)  NOT NULL DEFAULT 'VERIFYING',
    build_number   INTEGER,
    build_commit   CHAR(40),
    image_digest   VARCHAR(80),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_project_commit UNIQUE (project, commit_sha),
    CONSTRAINT ck_status CHECK (status IN
        ('VERIFYING','TO_FIX','VERIFIED','DEPLOYING','READY','DEPLOY_FAILED')),
    CONSTRAINT ck_sha CHECK (commit_sha ~ '^[0-9a-f]{40}$'),
    CONSTRAINT ck_digest CHECK (image_digest IS NULL OR image_digest ~ '^sha256:[0-9a-f]{64}$')
);
CREATE INDEX idx_submissions_project ON submissions(project);
