package com.puzzlerealm.backend.event;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.puzzlerealm.backend.event.model.RecoveryOfferedEvent;
import com.puzzlerealm.backend.event.model.RoundActivatedEvent;
import com.puzzlerealm.backend.event.model.RoundExpiredEvent;
import com.puzzlerealm.backend.event.model.RoundFailedEvent;
import com.puzzlerealm.backend.event.model.RoundSolvedEvent;
import com.puzzlerealm.backend.event.model.WordScrambleAnswerSubmittedEvent;
import com.puzzlerealm.backend.event.outbox.DomainEventOutboxService;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.event.outbox.OutboxEventRecorder;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.GameType;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OutboxEventRecorderTest {
    private final DomainEventOutboxService outbox = mock(DomainEventOutboxService.class);
    private final OutboxEventRecorder recorder = new OutboxEventRecorder(outbox);
    private final UUID session = UUID.randomUUID(), round = UUID.randomUUID(), player = UUID.randomUUID();
    private final Instant now = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void everyLifecycleEventIsAppendedToTheOutboxUnderItsStableTypeAndSessionAggregate() {
        var activated = new RoundActivatedEvent(UUID.randomUUID(), session, round, player, "WORD_SCRAMBLE",
                "EASY", now.plusSeconds(120), now);
        var submitted = new WordScrambleAnswerSubmittedEvent(UUID.randomUUID(), session, round, player, 1,
                false, now);
        var solved = new RoundSolvedEvent(UUID.randomUUID(), session, round, player, 250, now);
        var expired = new RoundExpiredEvent(UUID.randomUUID(), session, round, player, now);
        var failed = new RoundFailedEvent(UUID.randomUUID(), session, round, player, now);
        var offered = new RecoveryOfferedEvent(UUID.randomUUID(), session, round, player, now);

        recorder.on(activated);
        recorder.on(submitted);
        recorder.on(solved);
        recorder.on(expired);
        recorder.on(failed);
        recorder.on(offered);

        verify(outbox).record(EventTypes.ROUND_ACTIVATED, "GameSession", session, activated);
        verify(outbox).record(EventTypes.WORD_SCRAMBLE_ANSWER_SUBMITTED, "GameSession", session, submitted);
        verify(outbox).record(EventTypes.ROUND_SOLVED, "GameSession", session, solved);
        verify(outbox).record(EventTypes.ROUND_EXPIRED, "GameSession", session, expired);
        verify(outbox).record(EventTypes.ROUND_FAILED, "GameSession", session, failed);
        verify(outbox).record(EventTypes.RECOVERY_OFFERED, "GameSession", session, offered);
        verifyNoMoreInteractions(outbox);
    }

    @Test
    void answerSubmittedPayloadCarriesNoAnswerText() {
        for (var component : WordScrambleAnswerSubmittedEvent.class.getRecordComponents()) {
            org.junit.jupiter.api.Assertions.assertFalse(component.getName().toLowerCase().contains("answer")
                    && component.getType() == String.class, component.getName());
        }
    }
}
