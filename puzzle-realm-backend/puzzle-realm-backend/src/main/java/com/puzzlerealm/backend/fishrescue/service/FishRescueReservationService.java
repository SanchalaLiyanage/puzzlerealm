package com.puzzlerealm.backend.fishrescue.service;

import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.fishrescue.domain.FishRescueReservationStatus;
import com.puzzlerealm.backend.fishrescue.entity.FishRescueChallenge;
import com.puzzlerealm.backend.fishrescue.entity.FishRescueChallengeReservation;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueChallengeRepository;
import com.puzzlerealm.backend.fishrescue.repository.FishRescueChallengeReservationRepository;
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
  private final FishRescueChallengeReservationRepository reservations;
  private final FishRescueChallengeRepository challenges;
  private final GameSessionRepository sessions;
  private final GameRoundRepository rounds;
  private final PlayerProfileRepository profiles;
  private final CurrentUserProvider current;
  private final Clock clock;
  private final Duration leaseDuration;

  public FishRescueReservationService(
      FishRescueChallengeReservationRepository reservations,
      FishRescueChallengeRepository challenges,
      GameSessionRepository sessions,
      GameRoundRepository rounds,
      PlayerProfileRepository profiles,
      CurrentUserProvider current,
      Clock clock,
      @Value("${app.fish-rescue.reservation-lease:PT30S}") Duration leaseDuration) { //This is not the time allowed for the player to count fish. It is the time allowed for the challenge creation reservation to remain valid.
    this.reservations = reservations;
    this.challenges = challenges;
    this.sessions = sessions;
    this.rounds = rounds;
    this.profiles = profiles;
    this.current = current;
    this.clock = clock;
    if (leaseDuration.isNegative() || leaseDuration.isZero())
      throw new IllegalArgumentException("Reservation lease must be positive");
    this.leaseDuration = leaseDuration;
  }

  @Transactional
  public ReservationDecision reserve(UUID sessionId) {
    PlayerProfile player =
        profiles
            .findByUserId(current.userId())
            .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found"));
    //This finds the game session belonging to the authenticated player.
    GameSession session =
        sessions
            .findByIdAndPlayerIdForUpdate(sessionId, player.getId())
            .orElseThrow(() -> new ResourceNotFoundException("Game session was not found"));
    //Find the latest round - This retrieves the round with the highest round number.
    GameRound round =
        rounds
            .findTopByGameSessionIdOrderByRoundNumberDesc(session.getId())
            .orElseThrow(() -> new ResourceNotFoundException("Round was not found"));

    validateEligibility(session, round);

    //If a challenge has already been created for that round, the method returns it.
    FishRescueChallenge existingChallenge =
        challenges.findBySourceRoundId(round.getId()).orElse(null);
    if (existingChallenge != null) return ReservationDecision.existing(existingChallenge);

    //the service checks whether there is already a reservation for this round.
    Instant now = clock.instant();
    FishRescueChallengeReservation reservation =
        reservations.findBySourceRoundIdForUpdate(round.getId()).orElse(null);
    //No reservation exists
    if (reservation == null)
    {
      reservation =
          new FishRescueChallengeReservation(session, round, player, now, now.plus(leaseDuration));
      reservations.save(reservation);
    }
    //Reservation is completed
    else if (reservation.getStatus() == FishRescueReservationStatus.COMPLETED) {
      throw new InvalidGameStateException("Fish Rescue challenge has already been finalized");
    }
    //Reservation is active and lease has not expired
    else if (reservation.getStatus() == FishRescueReservationStatus.RESERVED
        && now.isBefore(reservation.getLeaseExpiresAt())) {
      throw new InvalidGameStateException("Fish Rescue challenge creation is already in progress");
    }
    //Reservation failed, or active lease expired
    else {
      reservation.reclaim(now, now.plus(leaseDuration));
    }
    return ReservationDecision.reserved(
        player.getId(), session.getId(), round.getId(), reservation.getReservationToken());
  }

  @Transactional
  public void providerFailed(UUID sourceRoundId, UUID reservationToken, String failureCode) {
    FishRescueChallengeReservation reservation =
        reservations
            .findBySourceRoundIdForUpdate(sourceRoundId)
            .orElseThrow(
                () -> new ResourceNotFoundException("Fish Rescue reservation was not found"));
    if (reservation.getStatus() == FishRescueReservationStatus.RESERVED
        && reservation.getReservationToken().equals(reservationToken)) {
      reservation.providerFailed(sanitizeFailureCode(failureCode), clock.instant());
    }
  }

  private void validateEligibility(GameSession session, GameRound round) {
    boolean supportedGame =
        session.getGameType() == GameType.CODEBREAK
            || session.getGameType() == GameType.WORD_SCRAMBLE;
    if (!supportedGame
        || session.getStatus() != GameSessionStatus.RECOVERY_PENDING
        || session.getRecoverySourceRoundId() == null
        || !session.getRecoverySourceRoundId().equals(round.getId())
        || round.getStatus() != GameRoundStatus.EXPIRED
        || !round.isRecoveryAvailable()) {
      throw new InvalidGameStateException("Fish Rescue is not eligible");
    }
  }

  private String sanitizeFailureCode(String code) {
    if (code == null || code.isBlank()) return "PROVIDER_UNAVAILABLE";
    return code.replaceAll("[^A-Z0-9_]", "_").substring(0, Math.min(64, code.length()));
  }

  public record ReservationDecision(
      UUID playerId,
      UUID gameSessionId,
      UUID sourceRoundId,
      UUID reservationToken,
      FishRescueChallenge existingChallenge) {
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
