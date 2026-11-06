-- Links a local account to an identity at an external OpenID Connect provider (Google).
-- (provider, subject) is the stable identity; e-mail addresses can change and are never used to match.
CREATE TABLE external_identities (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    provider VARCHAR(20) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_external_identities_provider_subject UNIQUE (provider, subject),
    CONSTRAINT uk_external_identities_user_provider UNIQUE (user_id, provider)
);
CREATE INDEX idx_external_identities_user ON external_identities(user_id);
