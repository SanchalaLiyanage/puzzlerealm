package com.puzzlerealm.backend.fishrescue.service;

import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.fishgame.domain.FishGamePuzzle;
import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import com.puzzlerealm.backend.fishrescue.entity.FishRescueChallenge;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueChallengeRepository;
import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import com.puzzlerealm.backend.game.domain.GameSessionStatus;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.repository.GameRoundRepository;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FishRescueChallengeFinalizationService {
    private final FishRescueChallengeRepository challenges;
    private final GameSessionRepository sessions;
    private final GameRoundRepository rounds;
    private final Clock clock;
    private final Duration challengeDuration;

    public FishRescueChallengeFinalizationService(FishRescueChallengeRepository challenges,
            GameSessionRepository sessions, GameRoundRepository rounds, Clock clock,
            @Value("${app.fish-rescue.challenge-duration:PT60S}") Duration challengeDuration) {
        this.challenges = challenges;
        this.sessions = sessions;
        this.rounds = rounds;
        this.clock = clock;
        this.challengeDuration = challengeDuration;
    }

    @Transactional
    public FishRescueChallenge finalizeChallenge(UUID playerId, UUID sessionId, UUID sourceRoundId,
            UUID token, FishGamePuzzle puzzle) {
        GameSession session = sessions.findByIdAndPlayerIdForUpdate(sessionId, playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Game session was not found"));
        FishRescueChallenge challenge = challenges.findBySourceRoundIdForUpdate(sourceRoundId)
                .orElseThrow(() -> new ResourceNotFoundException("Fish Rescue reservation was not found"));
        if (!token.equals(challenge.getReservationToken())
                || challenge.getStatus() != FishRescueChallengeStatus.RESERVED)
            throw new InvalidGameStateException("Fish Rescue reservation is no longer active");
        Instant now = clock.instant();
        if (!now.isBefore(challenge.getLeaseExpiresAt()))
            throw new InvalidGameStateException("Fish Rescue reservation has expired");
        GameRound round = rounds.findById(sourceRoundId)
                .orElseThrow(() -> new ResourceNotFoundException("Round was not found"));
        if (session.getStatus() != GameSessionStatus.RECOVERY_PENDING
                || !sourceRoundId.equals(session.getRecoverySourceRoundId())
                || round.getStatus() != GameRoundStatus.EXPIRED || !round.isRecoveryAvailable())
            throw new InvalidGameStateException("Fish Rescue is not eligible");
        challenge.activate(puzzle.questionImage().toString(), puzzle.fishCount(), puzzle.chestCount(), now,
                now.plus(challengeDuration));
        return challenge;
    }
}
