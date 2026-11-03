package com.puzzlerealm.backend.fishrescue.service;

import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.fishgame.client.FishGameApiClient;
import com.puzzlerealm.backend.fishgame.exception.FishGameProviderException;
import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import com.puzzlerealm.backend.fishrescue.dto.FishRescueDtos.Answer;
import com.puzzlerealm.backend.fishrescue.dto.FishRescueDtos.Challenge;
import com.puzzlerealm.backend.fishrescue.dto.FishRescueDtos.Result;
import com.puzzlerealm.backend.fishrescue.dto.FishRescueDtos.Start;
import com.puzzlerealm.backend.fishrescue.entity.FishRescueAttempt;
import com.puzzlerealm.backend.fishrescue.entity.FishRescueChallenge;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueAttemptRepository;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueChallengeRepository;
import com.puzzlerealm.backend.game.entity.RecoveryContinuationTransition;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.fishrescue.config.RecoveryRewardProperties;
import com.puzzlerealm.backend.event.model.RecoveryGrantedEvent;
import com.puzzlerealm.backend.event.outbox.DomainEventOutboxService;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class FishRescueChallengeService {
    private final FishRescueChallengeRepository challenges;
    private final FishRescueAttemptRepository attempts;
    private final PlayerProfileRepository profiles;
    private final CurrentUserProvider current;
    private final FishGameApiClient api;
    private final FishRescueReservationService reservations;
    private final FishRescueChallengeFinalizationService finalization;
    private final GameSessionRepository sessions;
    private final RecoveryRewardProperties rewards;
    private final ApplicationEventPublisher events;
    private final DomainEventOutboxService outbox;
    private final Clock clock;

    public FishRescueChallengeService(FishRescueChallengeRepository challenges, FishRescueAttemptRepository attempts,
            PlayerProfileRepository profiles, CurrentUserProvider current, FishGameApiClient api,
            FishRescueReservationService reservations, FishRescueChallengeFinalizationService finalization, GameSessionRepository sessions, RecoveryRewardProperties rewards, ApplicationEventPublisher events, DomainEventOutboxService outbox, Clock clock) {
        this.challenges=challenges; this.attempts=attempts; this.profiles=profiles; this.current=current; this.api=api;
        this.reservations=reservations; this.finalization=finalization; this.sessions=sessions; this.rewards=rewards; this.events=events; this.outbox=outbox; this.clock=clock;
    }

    /** Deliberately non-transactional: the provider call must never share a database transaction. */
    public Challenge start(Start request) {
        if (request == null || request.gameSessionId() == null) throw new IllegalArgumentException("Invalid Fish Rescue start request");
        var decision = reservations.reserve(request.gameSessionId());
        if (decision.hasExistingChallenge()) return view(decision.existingChallenge());
        if (TransactionSynchronizationManager.isActualTransactionActive()) throw new IllegalStateException("Fish Rescue provider call must not run inside a transaction");
        try {
            var puzzle = api.retrievePuzzle();
            return view(finalization.finalizeChallenge(decision.playerId(), decision.gameSessionId(), decision.sourceRoundId(), decision.reservationToken(), puzzle));
        } catch (FishGameProviderException ex) {
            reservations.providerFailed(decision.sourceRoundId(), decision.reservationToken(), "PROVIDER_" + ex.category().name());
            throw ex;
        }
    }

    @Transactional(readOnly=true) public Challenge get(UUID id) { return view(owned(id,false)); }
    @Transactional public Result answer(UUID id, Answer input) {
        if(input==null||input.requestId()==null||input.fishCount()==null||input.fishCount()<0) throw new IllegalArgumentException("Invalid fish answer");
        var challenge=owned(id,true); var prior=attempts.findByChallengeIdAndRequestId(id,input.requestId());
        if(prior.isPresent()){ if(prior.get().getSubmittedFishCount()!=input.fishCount()) throw new InvalidGameStateException("requestId was reused with a different answer"); return new Result(prior.get().isCorrect(),prior.get().getResultingStatus(),prior.get().isRecoveryGranted(),prior.get().getNewDeadlineAt(),null); }
        if(challenge.getStatus()!=FishRescueChallengeStatus.ACTIVE) throw new InvalidGameStateException("Challenge is not active");
        if(!clock.instant().isBefore(challenge.getExpiresAt())){challenge.expire(clock.instant());throw new InvalidGameStateException("Challenge has expired");}
        boolean correct=challenge.getExpectedFishCount()==input.fishCount(); var now=clock.instant();
        if(!correct){challenge.fail(now);attempts.save(new FishRescueAttempt(challenge,input.requestId(),input.fishCount(),false,FishRescueChallengeStatus.FAILED,false,null,now));return new Result(false,FishRescueChallengeStatus.FAILED,false,null,null);}
        var session=sessions.findByIdAndPlayerIdForUpdate(challenge.getGameSession().getId(),challenge.getPlayer().getId()).orElseThrow(()->new ResourceNotFoundException("Game session was not found"));
        challenge.complete(now); java.time.Duration reward=rewards.forDifficulty(session.getDifficulty());
        RecoveryContinuationTransition.resume(session,challenge.getSourceRound(),now,reward,rewards.maximum()); challenge.markRewardApplied(now); var deadline=challenge.getSourceRound().getDeadlineAt(); attempts.save(new FishRescueAttempt(challenge,input.requestId(),input.fishCount(),true,FishRescueChallengeStatus.COMPLETED,true,deadline,now)); outbox.record("RECOVERY_GRANTED","GameSession",session.getId(),new RecoveryGrantedEvent(UUID.randomUUID(),session.getId(),challenge.getSourceRound().getId(),challenge.getPlayer().getId(),challenge.getId(),reward,deadline,now)); return new Result(true,FishRescueChallengeStatus.COMPLETED,true,deadline,Math.max(0,1-session.getRecoveryCount()));
    }
    @Transactional(readOnly=true) public Result result(UUID id) { var challenge=owned(id,false); return new Result(challenge.getStatus()==FishRescueChallengeStatus.COMPLETED,challenge.getStatus(),challenge.getRewardAppliedAt()!=null,null,null); }
    private FishRescueChallenge owned(UUID id,boolean lock){ var player=profiles.findByUserId(current.userId()).orElseThrow(()->new ResourceNotFoundException("Player profile was not found")); return (lock?challenges.findByIdAndPlayerIdForUpdate(id,player.getId()):challenges.findByIdAndPlayerId(id,player.getId())).orElseThrow(()->new ResourceNotFoundException("Challenge was not found")); }
    private Challenge view(FishRescueChallenge challenge){ return new Challenge(challenge.getId(),challenge.getImageUrl(),challenge.getStatus(),challenge.getExpiresAt()); }
}
