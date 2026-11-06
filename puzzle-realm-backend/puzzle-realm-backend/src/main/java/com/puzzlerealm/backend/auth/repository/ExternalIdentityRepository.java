package com.puzzlerealm.backend.auth.repository;

import com.puzzlerealm.backend.auth.entity.ExternalIdentity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExternalIdentityRepository extends JpaRepository<ExternalIdentity, UUID> {
    Optional<ExternalIdentity> findByProviderAndSubject(String provider, String subject);
}
