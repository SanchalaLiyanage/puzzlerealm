package com.puzzlerealm.backend.game.controller;
import com.puzzlerealm.backend.game.api.GameSessionApi;
import com.puzzlerealm.backend.game.dto.*;
import com.puzzlerealm.backend.game.service.GameSessionService; import com.puzzlerealm.backend.game.service.RoundFailureService; import com.puzzlerealm.backend.security.CurrentUserProvider; import com.puzzlerealm.backend.game.repository.GameSessionRepository; import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository; import com.puzzlerealm.backend.common.exception.ResourceNotFoundException; import java.time.Clock;
import java.util.UUID;
import org.springframework.web.bind.annotation.RestController;
@RestController
public class GameSessionController implements GameSessionApi {
    private final GameSessionService service; private final RoundFailureService failures; private final CurrentUserProvider current; private final GameSessionRepository sessions; private final PlayerProfileRepository profiles; private final Clock clock; public GameSessionController(GameSessionService service,RoundFailureService failures,CurrentUserProvider current,GameSessionRepository sessions,PlayerProfileRepository profiles,Clock clock) { this.service=service;this.failures=failures;this.current=current;this.sessions=sessions;this.profiles=profiles;this.clock=clock; }
    public GameSessionResponse start(StartGameRequest request) { return service.start(request); }
    public GameSessionResponse active() { return service.active(); }
    public GameSessionResponse get(UUID sessionId) { return service.get(sessionId); }
    public GameRoundResponse currentRound(UUID sessionId) { return service.currentRound(sessionId); }
    public TimeoutResponse timeout(UUID sessionId) { var player=profiles.findByUserId(current.userId()).orElseThrow(()->new ResourceNotFoundException("Player profile was not found")).getId(); var round=failures.expire(sessionId, player); var session=sessions.findByIdAndPlayerId(sessionId, player).orElseThrow(); return new TimeoutResponse(session.getStatus(),round.getStatus(),session.getRemainingLives(),round.getDeadlineAt(),clock.instant(),session.getStatus()==com.puzzlerealm.backend.game.domain.GameSessionStatus.RECOVERY_PENDING&&round.isRecoveryAvailable()); }
    public void abandon(UUID sessionId) { service.abandon(sessionId); }
}
