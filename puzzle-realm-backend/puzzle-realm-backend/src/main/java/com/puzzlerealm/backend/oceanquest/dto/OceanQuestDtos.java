package com.puzzlerealm.backend.oceanquest.dto;

import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.oceanquest.domain.ChallengeStatus;
import com.puzzlerealm.backend.oceanquest.domain.OceanQuestScoring;
import com.puzzlerealm.backend.oceanquest.domain.RunStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Public wire contract. Expected fish counts appear only on closed challenges (revealedFishCount). */
public final class OceanQuestDtos {
    private OceanQuestDtos() {
    }

    public record MissionSummary(String code, String name, String tagline, Difficulty difficulty,
            int challengeCount, int secondsPerChallenge,
            int maxAttempts, int basePoints, boolean unlocked, String unlockRequirement, int bestScore,
            int timesPassed, UUID activeRunId) {
    }

    public record ChallengeView(UUID id, int number, String imageUrl, ChallengeStatus status, int maxAttempts,
            int attemptsUsed,
            int attemptsRemaining, Instant issuedAt, Instant deadlineAt, int earnedPoints,
            Integer revealedFishCount) {
    }

    public record RunResponse(UUID id, String missionCode, String missionName, Difficulty difficulty,
            RunStatus status, boolean passed,
            int totalChallenges, int finishedChallenges, int correctCount, int score, int currentStreak,
            int bestStreak, double accuracy,
            Instant startedAt, Instant completedAt, Instant serverTime, boolean needsChallenge,
            ChallengeView challenge,
            List<ChallengeView> results) {
    }

    public record SubmitRequest(@NotNull UUID requestId, @NotNull @Min(0) @Max(999) Integer fishCount) {
    }

    public record SubmitResponse(boolean correct, ChallengeStatus challengeStatus, int attemptsRemaining,
            int pointsEarned,
            OceanQuestScoring.Breakdown breakdown, Integer revealedFishCount, RunResponse run) {
    }

    public record AchievementView(String code, String title, String description, boolean unlocked,
            Instant unlockedAt) {
    }

    public record StatsResponse(int missionsPlayed, int missionsPassed, long challengesAttempted,
            long challengesSolved, double accuracy,
            long totalPoints, int bestStreak, List<AchievementView> achievements) {
    }

    public record LeaderboardEntry(int rank, String displayName, int score) {
    }

    public record HistoryEntry(UUID runId, String missionCode, String missionName, RunStatus status,
            int score, int correctCount,
            int totalChallenges, int bestStreak, Instant completedAt) {
    }
}
