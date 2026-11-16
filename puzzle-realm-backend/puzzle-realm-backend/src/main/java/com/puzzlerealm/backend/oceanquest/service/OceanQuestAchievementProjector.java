package com.puzzlerealm.backend.oceanquest.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.puzzlerealm.backend.event.model.OceanQuestEvents.AchievementUnlocked;
import com.puzzlerealm.backend.event.outbox.DomainEventDispatcher.DispatchedDomainEvent;
import com.puzzlerealm.backend.event.outbox.DomainEventOutboxService;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.oceanquest.domain.OceanQuestAchievement;
import com.puzzlerealm.backend.common.persistence.PlayerAchievement;
import com.puzzlerealm.backend.common.persistence.PlayerAchievementRepository;
import com.puzzlerealm.backend.event.outbox.ConsumedEvents;
import java.time.Clock;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Event consumer that awards achievements. It reacts only to outbox deliveries. Delivery is at-least-once, so the
 * processed-events ledger plus the unique (player, code) constraint guarantee a redelivery never unlocks anything twice.
 */
@Component
public class OceanQuestAchievementProjector {
    static final String CONSUMER = "ocean-quest-achievements";

    private final ConsumedEvents consumed;
    private final PlayerAchievementRepository achievements;
    private final DomainEventOutboxService outbox;
    private final ObjectMapper json;
    private final Clock clock;

    public OceanQuestAchievementProjector(ConsumedEvents consumed,
            PlayerAchievementRepository achievements,
            DomainEventOutboxService outbox, ObjectMapper json, Clock clock) {
        this.consumed = consumed;
        this.achievements = achievements;
        this.outbox = outbox;
        this.json = json;
        this.clock = clock;
    }

    @EventListener
    @Transactional
    public void on(DispatchedDomainEvent event) {
        String type = event.eventType();
        boolean solved = EventTypes.OCEAN_QUEST_CHALLENGE_SOLVED.equals(type);
        boolean mission = EventTypes.OCEAN_QUEST_MISSION_COMPLETED.equals(type);
        if (!solved && !mission)
            return;
        if (consumed.isConsumed(CONSUMER, event.eventId()))
            return;
        JsonNode payload = parse(event);
        UUID player = UUID.fromString(payload.required("playerId").asText());
        if (solved) {
            unlock(player, OceanQuestAchievement.FIRST_CATCH);
            if (payload.path("streak").asInt() >= 5)
                unlock(player, OceanQuestAchievement.SHARP_EYE);
            if (payload.path("timeRemainingFraction").asDouble() > 0.8)
                unlock(player, OceanQuestAchievement.SPEED_SPOTTER);
        } else {
            if (payload.path("passed").asBoolean()) {
                switch (payload.path("missionCode").asText()) {
                case "CORAL_FRONTIER" -> unlock(player, OceanQuestAchievement.CORAL_PIONEER);
                case "TWILIGHT_CURRENT" -> unlock(player, OceanQuestAchievement.TWILIGHT_WALKER);
                case "ABYSSAL_DEPTHS" -> unlock(player, OceanQuestAchievement.DEEP_DIVER);
                default -> {
                }
                }
            }
            if (payload.path("perfect").asBoolean())
                unlock(player, OceanQuestAchievement.FLAWLESS_DIVE);
        }
        consumed.markConsumed(CONSUMER, event.eventId(), clock.instant());
    }

    private void unlock(UUID player, OceanQuestAchievement achievement) {
        if (achievements.existsByPlayerIdAndCode(player, achievement.name()))
            return;
        var now = clock.instant();
        achievements.save(new PlayerAchievement(player, achievement.name(), now));
        outbox.record(EventTypes.OCEAN_QUEST_ACHIEVEMENT_UNLOCKED, "Player", player,
                new AchievementUnlocked(UUID.randomUUID(), player, achievement.name(), now));
    }

    private JsonNode parse(DispatchedDomainEvent event) {
        try {
            return json.readTree(event.payload());
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Malformed " + event.eventType() + " payload for event " + event.eventId(), ex);
        }
    }
}
