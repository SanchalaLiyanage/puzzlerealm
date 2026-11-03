package com.puzzlerealm.backend.event.listener;
import com.puzzlerealm.backend.event.model.GameStartedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
@Component
public class GameAuditListener {
    private static final Logger log=LoggerFactory.getLogger(GameAuditListener.class);
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onGameStarted(GameStartedEvent event) { log.info("game_started sessionId={} playerId={}", event.sessionId(), event.playerId()); }
}
