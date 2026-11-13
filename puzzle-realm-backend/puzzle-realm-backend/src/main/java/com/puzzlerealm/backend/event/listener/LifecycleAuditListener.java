package com.puzzlerealm.backend.event.listener;

import com.puzzlerealm.backend.event.model.GameStartedEvent;
import com.puzzlerealm.backend.event.model.IdentityEvents.AccountLockedEvent;
import com.puzzlerealm.backend.event.model.IdentityEvents.UserLoggedInEvent;
import com.puzzlerealm.backend.event.model.IdentityEvents.UserRegisteredEvent;
import com.puzzlerealm.backend.event.model.LifeLostEvent;
import com.puzzlerealm.backend.event.model.RecoveryOfferedEvent;
import com.puzzlerealm.backend.event.model.RoundExpiredEvent;
import com.puzzlerealm.backend.event.model.RoundFailedEvent;
import com.puzzlerealm.backend.event.model.RoundSolvedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Structured audit trail. Each handler is bound to one concrete event type, so adding an event never
 * silently changes what is logged, and handlers run only after the originating transaction commits
 * (a rolled-back change is never reported). {@code fallbackExecution} covers non-transactional
 * publishers such as login. Logged fields are identifiers only, never credentials.
 */
@Component
public class LifecycleAuditListener {
    private static final Logger log = LoggerFactory.getLogger(LifecycleAuditListener.class);

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(GameStartedEvent e) {
        log.info("audit type=GAME_STARTED sessionId={} playerId={}", e.sessionId(), e.playerId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(RoundSolvedEvent e) {
        log.info("audit type=ROUND_SOLVED sessionId={} roundId={} score={}", e.sessionId(), e.roundId(),
                e.earnedScore());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(RoundExpiredEvent e) {
        log.info("audit type=ROUND_EXPIRED sessionId={} roundId={}", e.sessionId(), e.roundId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(RoundFailedEvent e) {
        log.info("audit type=ROUND_FAILED sessionId={} roundId={}", e.sessionId(), e.roundId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(LifeLostEvent e) {
        log.info("audit type=LIFE_LOST sessionId={} livesRemaining={}", e.sessionId(), e.livesRemaining());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(RecoveryOfferedEvent e) {
        log.info("audit type=RECOVERY_OFFERED sessionId={} roundId={}", e.sessionId(), e.roundId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(UserRegisteredEvent e) {
        log.info("audit type=USER_REGISTERED userId={}", e.userId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(UserLoggedInEvent e) {
        log.info("audit type=USER_LOGGED_IN userId={}", e.userId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(AccountLockedEvent e) {
        log.warn("audit type=ACCOUNT_LOCKED userId={} until={}", e.userId(), e.lockedUntil());
    }
}
