CREATE TABLE revoked_access_tokens (
    jti VARCHAR(100) PRIMARY KEY,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_revoked_access_tokens_expires_at
    ON revoked_access_tokens(expires_at);