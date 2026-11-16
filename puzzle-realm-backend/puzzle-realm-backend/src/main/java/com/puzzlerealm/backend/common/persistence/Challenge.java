package com.puzzlerealm.backend.common.persistence;

import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * Row identity for the {@code challenges} table, which holds both Fish Rescue challenges (including their
 * reservation while the Fish Game API is being called) and Ocean Quest challenges. Everything else is mapped by the
 * game's own subclass, so the two games share storage but not behaviour.
 */
@Entity
@Table(name = "challenges")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "kind", length = 16)
public abstract class Challenge {
    @Id
    protected UUID id;

    protected Challenge() {
    }

    public UUID getId() {
        return id;
    }
}
