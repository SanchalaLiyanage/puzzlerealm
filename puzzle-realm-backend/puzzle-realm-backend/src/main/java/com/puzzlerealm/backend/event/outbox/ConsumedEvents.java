package com.puzzlerealm.backend.event.outbox;

import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Which consumers have handled which outbox event, kept on the event's own row ({@code consumed_by}, a JSON object of
 * consumer name to instant). It is written with a single atomic {@code ||} update instead of through the
 * {@link DomainEventOutbox} entity, so two consumers finishing the same event at once cannot overwrite each other's
 * mark, and a consumer can never clobber the dispatcher's status change.
 */
@Repository
public class ConsumedEvents {
    private final NamedParameterJdbcTemplate jdbc;

    public ConsumedEvents(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean isConsumed(String consumer, UUID eventId) {
        Integer n = jdbc.queryForObject(
                "SELECT count(*) FROM domain_event_outbox WHERE id = :id AND jsonb_exists(consumed_by, :consumer)",
                new MapSqlParameterSource("id", eventId).addValue("consumer", consumer), Integer.class);
        return n != null && n > 0;
    }

    public void markConsumed(String consumer, UUID eventId, Instant at) {
        jdbc.update("""
                UPDATE domain_event_outbox
                   SET consumed_by = consumed_by || jsonb_build_object(CAST(:consumer AS text), CAST(:at AS text))
                 WHERE id = :id""",
                new MapSqlParameterSource("id", eventId).addValue("consumer", consumer).addValue("at",
                        at.toString()));
    }
}
