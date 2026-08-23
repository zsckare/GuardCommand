CREATE TABLE refresh_tokens (
                                id UUID PRIMARY KEY,

                                session_id UUID NOT NULL,

                                token_hash VARCHAR(128) NOT NULL,

                                expires_at TIMESTAMPTZ NOT NULL,

                                used_at TIMESTAMPTZ,
                                revoked_at TIMESTAMPTZ,

                                created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                CONSTRAINT fk_refresh_tokens_session
                                    FOREIGN KEY (session_id)
                                        REFERENCES auth_sessions(id),

                                CONSTRAINT uq_refresh_tokens_hash
                                    UNIQUE (token_hash)
);

CREATE INDEX idx_refresh_tokens_session
    ON refresh_tokens(session_id);

CREATE INDEX idx_refresh_tokens_active
    ON refresh_tokens(session_id, expires_at)
    WHERE revoked_at IS NULL
  AND used_at IS NULL;