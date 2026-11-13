package com.puzzlerealm.backend.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** An account's identity at an external OpenID Connect provider, keyed by the provider's stable subject. */
@Entity
@Table(name = "external_identities")
public class ExternalIdentity {
    @Id
    private UUID id;
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(nullable = false, length = 20)
    private String provider;
    @Column(nullable = false, length = 255)
    private String subject;
    @Column(nullable = false)
    private Instant createdAt;

    protected ExternalIdentity() {
    }

    public ExternalIdentity(UUID userId, String provider, String subject, Instant now) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.provider = provider;
        this.subject = subject;
        this.createdAt = now;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getProvider() {
        return provider;
    }

    public String getSubject() {
        return subject;
    }
}
