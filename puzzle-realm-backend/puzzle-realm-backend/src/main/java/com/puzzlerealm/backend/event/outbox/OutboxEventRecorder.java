package com.puzzlerealm.backend.event.outbox;

import com.puzzlerealm.backend.event.model.GameStartedEvent;
import com.puzzlerealm.backend.event.model.IdentityEvents.AccountLockedEvent;
import com.puzzlerealm.backend.event.model.IdentityEvents.UserLoggedInEvent;
import com.puzzlerealm.backend.event.model.IdentityEvents.UserRegisteredEvent;
import com.puzzlerealm.backend.event.model.LifeLostEvent;
import com.puzzlerealm.backend.event.model.RecoveryOfferedEvent;
import com.puzzlerealm.backend.event.model.RoundActivatedEvent;
import com.puzzlerealm.backend.event.model.RoundExpiredEvent;
import com.puzzlerealm.backend.event.model.RoundFailedEvent;
import com.puzzlerealm.backend.event.model.RoundSolvedEvent;
import com.puzzlerealm.backend.event.model.WordScrambleAnswerSubmittedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Transactional-outbox bridge. Domain services publish plain in-process events <em>after</em> mutating
 * state; these synchronous listeners run inside the same database transaction and append a durable
 * outbox row, so an event exists if and only if the state transition committed. The scheduled
 * {@link DomainEventDispatcher} later delivers the rows to consumers with retry and back-off.
 * (Fish Rescue records {@code RECOVERY_GRANTED} itself, so it is intentionally not listed here.)
 */
@Component
public class OutboxEventRecorder {
    private static final String AGGREGATE = "GameSession";
    private final DomainEventOutboxService outbox;

    public OutboxEventRecorder(DomainEventOutboxService outbox) {
        this.outbox = outbox;
    }

    @EventListener
    public void on(RoundActivatedEvent event) {
        outbox.record(EventTypes.ROUND_ACTIVATED, AGGREGATE, event.sessionId(), event);
    }

    @EventListener
    public void on(GameStartedEvent event) {
        outbox.record(EventTypes.GAME_STARTED, AGGREGATE, event.sessionId(), event);
    }

    @EventListener
    public void on(LifeLostEvent event) {
        outbox.record(EventTypes.LIFE_LOST, AGGREGATE, event.sessionId(), event);
    }

    @EventListener
    public void on(UserRegisteredEvent event) {
        outbox.record(EventTypes.USER_REGISTERED, "User", event.userId(), event);
    }

    @EventListener
    public void on(UserLoggedInEvent event) {
        outbox.record(EventTypes.USER_LOGGED_IN, "User", event.userId(), event);
    }

    @EventListener
    public void on(AccountLockedEvent event) {
        outbox.record(EventTypes.ACCOUNT_LOCKED, "User", event.userId(), event);
    }

    @EventListener
    public void on(WordScrambleAnswerSubmittedEvent event) {
        outbox.record(EventTypes.WORD_SCRAMBLE_ANSWER_SUBMITTED, AGGREGATE, event.sessionId(), event);
    }

    @EventListener
    public void on(RoundSolvedEvent event) {
        outbox.record(EventTypes.ROUND_SOLVED, AGGREGATE, event.sessionId(), event);
    }

    @EventListener
    public void on(RoundExpiredEvent event) {
        outbox.record(EventTypes.ROUND_EXPIRED, AGGREGATE, event.sessionId(), event);
    }

    @EventListener
    public void on(RoundFailedEvent event) {
        outbox.record(EventTypes.ROUND_FAILED, AGGREGATE, event.sessionId(), event);
    }

    @EventListener
    public void on(RecoveryOfferedEvent event) {
        outbox.record(EventTypes.RECOVERY_OFFERED, AGGREGATE, event.sessionId(), event);
    }
}
