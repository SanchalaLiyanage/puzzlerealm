package com.puzzlerealm.backend.game.service;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.event.model.GameStartedEvent;
import com.puzzlerealm.backend.game.dto.*;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import com.puzzlerealm.backend.game.domain.GameSessionStatus;
import com.puzzlerealm.backend.game.domain.DifficultyRuleBook;
import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import com.puzzlerealm.backend.fishrescue.domain.FishRescueReservationStatus;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueChallengeRepository;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueChallengeReservationRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GameSessionServiceImpl implements GameSessionService {
    private final GameSessionRepository repository; private final PlayerProfileRepository profiles; private final CurrentUserProvider current; private final ApplicationEventPublisher events; private final Clock clock; private final GameRoundLifecycleService rounds; private final DifficultyRuleBook rules; private final java.util.Map<com.puzzlerealm.backend.game.domain.GameType,GamePuzzleInitializer> initializers; private final FishRescueChallengeRepository challenges; private final FishRescueChallengeReservationRepository reservations; private final int maxRecoveries;
    public GameSessionServiceImpl(GameSessionRepository repository, PlayerProfileRepository profiles, CurrentUserProvider current, ApplicationEventPublisher events, Clock clock, GameRoundLifecycleService rounds, DifficultyRuleBook rules, java.util.List<GamePuzzleInitializer> initializerList, FishRescueChallengeRepository challenges, FishRescueChallengeReservationRepository reservations, @Value("${app.fish-rescue.max-recoveries:1}") int maxRecoveries) { this.repository=repository;this.profiles=profiles;this.current=current;this.events=events;this.clock=clock;this.rounds=rounds;this.rules=rules;this.initializers=initializerList.stream().collect(java.util.stream.Collectors.toMap(GamePuzzleInitializer::supportedGameType,i->i));this.challenges=challenges;this.reservations=reservations;this.maxRecoveries=maxRecoveries; }
    @Override @Transactional public GameSessionResponse start(StartGameRequest request) {
        GamePuzzleInitializer initializer=java.util.Optional.ofNullable(initializers.get(request.gameType())).orElseThrow(()->new IllegalArgumentException("Game type is not implemented")); Instant now=clock.instant(); Duration duration=initializer.roundDuration(request.difficulty()).orElseGet(()->rules.forDifficulty(request.difficulty()).roundDuration()); java.util.UUID playerId=profiles.findByUserId(current.userId()).orElseThrow(()->new ResourceNotFoundException("Player profile was not found")).getId(); GameSession session=repository.save(new GameSession(playerId, request.gameType(), request.difficulty(), now, now.plus(duration))); com.puzzlerealm.backend.game.entity.GameRound round=rounds.createPreparing(session,duration); initializer.initializePuzzle(round,request.difficulty()); var active=rounds.activate(round.getId(),duration);
        events.publishEvent(new GameStartedEvent(session.getId(), session.getPlayerId()));
        events.publishEvent(new com.puzzlerealm.backend.event.model.RoundActivatedEvent(UUID.randomUUID(), session.getId(), active.getId(), playerId, session.getGameType(), session.getDifficulty(), active.getDeadlineAt(), now)); return response(session);
    }
    /** Reading a session must not bypass RoundFailureService's atomic timeout/life-loss/recovery flow. */
    @Override @Transactional(readOnly=true) public GameSessionResponse get(UUID sessionId) { return response(owned(sessionId)); }
    @Override @Transactional(readOnly=true) public GameSessionResponse active(){return response(repository.findTopByPlayerIdAndStatusInOrderByStartedAtDesc(player(), java.util.List.of(GameSessionStatus.ACTIVE,GameSessionStatus.RECOVERY_PENDING)).orElseThrow(()->new ResourceNotFoundException("Active game session was not found")));}
    @Override @Transactional(readOnly=true) public GameRoundResponse currentRound(UUID id){GameSession session=owned(id);var r=rounds.current(session);return new GameRoundResponse(r.getId(),r.getRoundNumber(),r.getStatus(),r.getStartedAt(),r.getDeadlineAt(),r.getAttemptsUsed(),rules.forDifficulty(session.getDifficulty()).maxAttempts());}
    @Override @Transactional public void abandon(UUID id){owned(id).abandon();}
    private GameSession owned(UUID id){return repository.findByIdAndPlayerId(id,player()).orElseThrow(()->new ResourceNotFoundException("Game session was not found"));} private java.util.UUID player(){return profiles.findByUserId(current.userId()).orElseThrow(()->new ResourceNotFoundException("Player profile was not found")).getId();}
    private GameSessionResponse response(GameSession s) { return new GameSessionResponse(s.getId(),s.getGameType(),s.getDifficulty(),s.getStatus(),s.getRemainingLives(),s.getScore(),s.getDeadline(),recovery(s)); }
    private RecoveryStatusResponse recovery(GameSession session) { java.util.UUID sourceRoundId=session.getRecoverySourceRoundId(); int remaining=Math.max(0,maxRecoveries-session.getRecoveryCount()); if(sourceRoundId==null)return new RecoveryStatusResponse(false,null,session.getRecoveryCount(),remaining,null,null,false); var challenge=challenges.findBySourceRoundId(sourceRoundId).orElse(null); var reservation=reservations.findBySourceRoundId(sourceRoundId).orElse(null); boolean inProgress=reservation!=null&&reservation.getStatus()==FishRescueReservationStatus.RESERVED&&clock.instant().isBefore(reservation.getLeaseExpiresAt()); boolean available=session.getStatus()==GameSessionStatus.RECOVERY_PENDING&&remaining>0&&challenge==null&&!inProgress; return new RecoveryStatusResponse(available,sourceRoundId,session.getRecoveryCount(),remaining,challenge==null?null:challenge.getId(),challenge==null?null:challenge.getStatus(),inProgress); }
}
