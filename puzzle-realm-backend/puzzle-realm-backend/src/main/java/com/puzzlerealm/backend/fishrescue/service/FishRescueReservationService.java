package com.puzzlerealm.backend.fishrescue.service;

import com.puzzlerealm.backend.auth.entity.Player;
import com.puzzlerealm.backend.auth.repository.PlayerRepository;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.fishrescue.domain.FishRescueChallengeStatus;
import com.puzzlerealm.backend.fishrescue.entity.FishRescueChallenge;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueChallengeRepository;
import com.puzzlerealm.backend.game.domain.GameRoundStatus;
import com.puzzlerealm.backend.game.domain.GameSessionStatus;
import com.puzzlerealm.backend.game.domain.GameType;
import com.puzzlerealm.backend.game.entity.GameRound;
import com.puzzlerealm.backend.game.entity.GameSession;
import com.puzzlerealm.backend.game.repository.GameRoundRepository;
import com.puzzlerealm.backend.game.repository.GameSessionRepository;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FishRescueReservationService {
    private final FishRescueChallengeRepository challenges;
    private final GameSessionRepository sessions;
    private final GameRoundRepository rounds;
    private final PlayerRepository players;
    private final CurrentUserProvider current;
    private final Clock clock;
    private final Duration leaseDuration;

    public FishRescueReservationService(FishRescueChallengeRepository challenges, GameSessionRepository sessions,
            GameRoundRepository rounds, PlayerRepository players, CurrentUserProvider current,
            Clock clock, @Value("${app.fish-rescue.reservation-lease:PT30S}") Duration leaseDuration) {
        this.challenges = challenges;
        this.sessions = sessions;
        this.rounds = rounds;
        this.players = players;
        this.current = current;
        this.clock = clock;
        if (leaseDuration.isNegative() || leaseDuration.isZero())
            throw new IllegalArgumentException("Reservation lease must be positive");
        this.leaseDuration = leaseDuration;
    }

    @Transactional
    public ReservationDecision reserve(UUID sessionId) {
        Player player = players.findByUserId(current.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found"));
        GameSession session = sessions.findByIdAndPlayerIdForUpdate(sessionId, player.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Game session was not found"));
        GameRound round = rounds.findTopByGameSessionIdOrderByRoundNumberDesc(session.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Round was not found"));
        validateEligibility(session, round);

        // One row per source round holds both the reservation and the challenge it becomes.
        Instant now = clock.instant();
        FishRescueChallenge row = challenges.findBySourceRoundIdForUpdate(round.getId()).orElse(null);
        if (row == null) {
            row = challenges.save(FishRescueChallenge.reserve(player, session, round, now,
                    now.plus(leaseDuration)));
        } else if (row.isIssued()) {
            return ReservationDecision.existing(row);
        } else if (row.getStatus() == FishRescueChallengeStatus.RESERVED
                && now.isBefore(row.getLeaseExpiresAt())) {
            throw new InvalidGameStateException("Fish Rescue challenge creation is already in progress");
        } else {
            row.reclaim(now, now.plus(leaseDuration));
        }
        return ReservationDecision.reserved(player.getId(), session.getId(), round.getId(),
                row.getReservationToken());
    }

    @Transactional
    public void providerFailed(UUID sourceRoundId, UUID reservationToken, String failureCode) {
        FishRescueChallenge reservation = challenges.findBySourceRoundIdForUpdate(sourceRoundId)
                .orElseThrow(() -> new ResourceNotFoundException("Fish Rescue reservation was not found"));
        if (reservation.getStatus() == FishRescueChallengeStatus.RESERVED
                && reservationToken.equals(reservation.getReservationToken())) {
            reservation.providerFailed(sanitizeFailureCode(failureCode), clock.instant());
        }
    }

    private void validateEligibility(GameSession session, GameRound round) {
        boolean supportedGame = session.getGameType() == GameType.CODEBREAK
                || session.getGameType() == GameType.WORD_SCRAMBLE;
        if (!supportedGame || session.getStatus() != GameSessionStatus.RECOVERY_PENDING
                || session.getRecoverySourceRoundId() == null
                || !session.getRecoverySourceRoundId().equals(round.getId())
                || round.getStatus() != GameRoundStatus.EXPIRED || !round.isRecoveryAvailable()) {
            throw new InvalidGameStateException("Fish Rescue is not eligible");
        }
    }

    private String sanitizeFailureCode(String code) {
        if (code == null || code.isBlank())
            return "PROVIDER_UNAVAILABLE";
        return code.replaceAll("[^A-Z0-9_]", "_").substring(0, Math.min(64, code.length()));
    }

    public record ReservationDecision(UUID playerId, UUID gameSessionId, UUID sourceRoundId,
            UUID reservationToken, FishRescueChallenge existingChallenge) {
        static ReservationDecision reserved(UUID playerId, UUID sessionId, UUID roundId, UUID token) {
            return new ReservationDecision(playerId, sessionId, roundId, token, null);
        }

        static ReservationDecision existing(FishRescueChallenge challenge) {
            return new ReservationDecision(null, null, null, null, challenge);
        }

        public boolean hasExistingChallenge() {
            return existingChallenge != null;
        }
    }
}
