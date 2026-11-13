package com.puzzlerealm.backend.game.service;

import com.puzzlerealm.backend.auth.service.CurrentPlayer;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.event.model.GameStartedEvent;
import com.puzzlerealm.backend.event.model.RoundActivatedEvent;
import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.game.domain.DifficultyRuleBook;
import com.puzzlerealm.backend.game.domain.GameSessionStatus;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.dto.GameRoundResponse;
import com.puzzlerealm.backend.game.dto.GameSessionResponse;
import com.puzzlerealm.backend.game.dto.RecoveryStatusResponse;
import com.puzzlerealm.backend.game.dto.StartGameRequest;
import com.puzzlerealm.backend.game.dto.TimeoutResponse;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orchestrates the lifecycle of a game session. Game-specific puzzle creation is delegated to
 * {@link GamePuzzleInitializer} strategies (open/closed: a new game adds an initializer, nothing here
 * changes), and recovery details come through the {@link RecoveryStatusSource} port, so this class
 * knows nothing about Fish Rescue internals.
 */
@Service
public class GameSessionServiceImpl implements GameSessionService {
    private final GameSessionRepository sessions;
    private final CurrentPlayer player;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final GameRoundLifecycleService rounds;
    private final RoundFailureService failures;
    private final DifficultyRuleBook rules;
    private final Map<GameType, GamePuzzleInitializer> initializers;
    private final RecoveryStatusSource recoveryStatus;
    private final int maxRecoveries;

    public GameSessionServiceImpl(GameSessionRepository sessions, CurrentPlayer player,
            ApplicationEventPublisher events, Clock clock, GameRoundLifecycleService rounds,
            RoundFailureService failures, DifficultyRuleBook rules,
            List<GamePuzzleInitializer> initializerList,
            RecoveryStatusSource recoveryStatus,
            @Value("${app.fish-rescue.max-recoveries:1}") int maxRecoveries) {
        this.sessions = sessions;
        this.player = player;
        this.events = events;
        this.clock = clock;
        this.rounds = rounds;
        this.failures = failures;
        this.rules = rules;
        this.initializers = initializerList.stream()
                .collect(Collectors.toMap(GamePuzzleInitializer::supportedGameType, i -> i));
        this.recoveryStatus = recoveryStatus;
        this.maxRecoveries = maxRecoveries;
    }

    @Override
    @Transactional
    public GameSessionResponse start(StartGameRequest request) {
        GamePuzzleInitializer initializer = Optional.ofNullable(initializers.get(request.gameType()))
                .orElseThrow(() -> new IllegalArgumentException("Game type is not implemented"));
        Instant now = clock.instant();
        Duration duration = initializer.roundDuration(request.difficulty())
                .orElseGet(() -> rules.forDifficulty(request.difficulty()).roundDuration());
        UUID playerId = player.id();

        GameSession session = sessions.save(
                new GameSession(playerId, request.gameType(), request.difficulty(), now, now.plus(duration)));
        GameRound round = rounds.createPreparing(session, duration);
        initializer.initializePuzzle(round, request.difficulty());
        GameRound active = rounds.activate(round.getId(), duration);

        events.publishEvent(new GameStartedEvent(UUID.randomUUID(), session.getId(), playerId, now));
        events.publishEvent(new RoundActivatedEvent(UUID.randomUUID(), session.getId(), active.getId(),
                playerId,
                session.getGameType().name(), session.getDifficulty().name(), active.getDeadlineAt(), now));
        return response(session);
    }

    /** Reading a session must not bypass {@link RoundFailureService}'s atomic timeout/life-loss/recovery flow. */
    @Override
    @Transactional(readOnly = true)
    public GameSessionResponse get(UUID sessionId) {
        return response(owned(sessionId));
    }

    @Override
    @Transactional(readOnly = true)
    public GameSessionResponse active() {
        GameSession session = sessions
                .findTopByPlayerIdAndStatusInOrderByStartedAtDesc(player.id(),
                        List.of(GameSessionStatus.ACTIVE, GameSessionStatus.RECOVERY_PENDING))
                .orElseThrow(() -> new ResourceNotFoundException("Active game session was not found"));
        return response(session);
    }

    @Override
    @Transactional(readOnly = true)
    public GameRoundResponse currentRound(UUID sessionId) {
        GameSession session = owned(sessionId);
        GameRound round = rounds.current(session);
        return new GameRoundResponse(round.getId(), round.getRoundNumber(), round.getStatus(),
                round.getStartedAt(),
                round.getDeadlineAt(), round.getAttemptsUsed(),
                rules.forDifficulty(session.getDifficulty()).maxAttempts());
    }

    @Override
    @Transactional
    public TimeoutResponse timeout(UUID sessionId) {
        UUID playerId = player.id();
        GameRound round = failures.expire(sessionId, playerId);
        GameSession session = sessions.findByIdAndPlayerId(sessionId, playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Game session was not found"));
        boolean recoveryAvailable = session.getStatus() == GameSessionStatus.RECOVERY_PENDING
                && round.isRecoveryAvailable();
        return new TimeoutResponse(session.getStatus(), round.getStatus(), session.getRemainingLives(),
                round.getDeadlineAt(), clock.instant(), recoveryAvailable);
    }

    @Override
    @Transactional
    public void abandon(UUID sessionId) {
        owned(sessionId).abandon();
    }

    private GameSession owned(UUID sessionId) {
        return sessions.findByIdAndPlayerId(sessionId, player.id())
                .orElseThrow(() -> new ResourceNotFoundException("Game session was not found"));
    }

    private GameSessionResponse response(GameSession s) {
        return new GameSessionResponse(s.getId(), s.getGameType(), s.getDifficulty(), s.getStatus(),
                s.getRemainingLives(), s.getScore(), s.getDeadline(), recovery(s));
    }

    private RecoveryStatusResponse recovery(GameSession session) {
        UUID sourceRoundId = session.getRecoverySourceRoundId();
        int remaining = Math.max(0, maxRecoveries - session.getRecoveryCount());
        if (sourceRoundId == null) {
            return new RecoveryStatusResponse(false, null, session.getRecoveryCount(), remaining, null, null,
                    false);
        }
        RecoveryStatusSource.Snapshot snapshot = recoveryStatus.forSourceRound(sourceRoundId);
        boolean available = session.getStatus() == GameSessionStatus.RECOVERY_PENDING
                && remaining > 0
                && snapshot.challengeId() == null
                && !snapshot.reservationInProgress();
        return new RecoveryStatusResponse(available, sourceRoundId, session.getRecoveryCount(), remaining,
                snapshot.challengeId(), snapshot.challengeStatus(), snapshot.reservationInProgress());
    }
}
