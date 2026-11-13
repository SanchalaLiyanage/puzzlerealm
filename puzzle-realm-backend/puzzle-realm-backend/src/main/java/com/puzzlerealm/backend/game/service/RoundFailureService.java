package com.puzzlerealm.backend.game.service;

import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.event.model.*;
import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import com.puzzlerealm.backend.game.entity.*;
import com.puzzlerealm.backend.game.repository.*;
import java.time.Clock;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoundFailureService {
    private final GameSessionRepository sessions;
    private final GameRoundRepository rounds;
    private final Clock clock;
    private final ApplicationEventPublisher events;
    private final RecoveryEligibilityPolicy eligibility;

    public RoundFailureService(GameSessionRepository s, GameRoundRepository r, Clock c,
            ApplicationEventPublisher e, RecoveryEligibilityPolicy eligibility) {
        sessions = s;
        rounds = r;
        clock = c;
        events = e;
        this.eligibility = eligibility;
    }

    @Transactional
    public GameRound expire(UUID sessionId, UUID playerId) {
        GameSession s = locked(sessionId, playerId);
        GameRound r = current(s);
        if (r.getStatus() == GameRoundStatus.ACTIVE && !clock.instant().isBefore(r.getDeadlineAt())) {
            var now = clock.instant();
            r.expire(now);
            s.loseLife();
            if (eligibility.eligible(s, r)) {
                r.grantRecoveryEligibility();
                s.offerRecovery(r.getId());
                events.publishEvent(
                        new RecoveryOfferedEvent(UUID.randomUUID(), s.getId(), r.getId(), playerId, now));
            } else {
                r.failAfterExpiry(now);
                s.failSession();
                events.publishEvent(
                        new RoundFailedEvent(UUID.randomUUID(), s.getId(), r.getId(), playerId, now));
            }
            events.publishEvent(
                    new RoundExpiredEvent(UUID.randomUUID(), s.getId(), r.getId(), playerId, now));
            events.publishEvent(new LifeLostEvent(UUID.randomUUID(), s.getId(), r.getId(), playerId, now,
                    s.getRemainingLives()));
        }
        return r;
    }

    @Transactional
    public void fail(UUID sessionId, UUID playerId) {
        GameSession s = locked(sessionId, playerId);
        GameRound r = current(s);
        var now = clock.instant();
        r.fail(now);
        s.loseLife();
        s.failSession();
        events.publishEvent(new RoundFailedEvent(UUID.randomUUID(), s.getId(), r.getId(), playerId, now));
        events.publishEvent(new LifeLostEvent(UUID.randomUUID(), s.getId(), r.getId(), playerId, now,
                s.getRemainingLives()));
    }

    /** Guesses ran out: offers Fish Rescue when eligible, otherwise ends the round and session. */
    @Transactional
    public GameRound exhaust(UUID sessionId, UUID playerId) {
        GameSession s = locked(sessionId, playerId);
        GameRound r = current(s);
        if (r.getStatus() != GameRoundStatus.ACTIVE)
            return r;
        var now = clock.instant();
        r.expire(now);
        r.markAttemptsExhausted();
        s.loseLife();
        if (eligibility.eligible(s, r)) {
            r.grantRecoveryEligibility();
            s.offerRecovery(r.getId());
            events.publishEvent(
                    new RecoveryOfferedEvent(UUID.randomUUID(), s.getId(), r.getId(), playerId, now));
        } else {
            r.failAfterExpiry(now);
            s.failSession();
            events.publishEvent(new RoundFailedEvent(UUID.randomUUID(), s.getId(), r.getId(), playerId, now));
        }
        events.publishEvent(new LifeLostEvent(UUID.randomUUID(), s.getId(), r.getId(), playerId, now,
                s.getRemainingLives()));
        return r;
    }

    private GameSession locked(UUID id, UUID player) {
        return sessions.findByIdAndPlayerIdForUpdate(id, player)
                .orElseThrow(() -> new ResourceNotFoundException("Game session was not found"));
    }

    private GameRound current(GameSession s) {
        return rounds.findTopByGameSessionIdOrderByRoundNumberDesc(s.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Round was not found"));
    }
}
