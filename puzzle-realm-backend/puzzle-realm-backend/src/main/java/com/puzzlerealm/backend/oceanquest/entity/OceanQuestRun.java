package com.puzzlerealm.backend.oceanquest.entity;

import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.oceanquest.domain.RunStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ocean_quest_runs")
public class OceanQuestRun {
    @Id
    private UUID id;
    @Column(name = "player_id", nullable = false)
    private UUID playerId;
    @Column(name = "mission_code", nullable = false, length = 40)
    private String missionCode;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RunStatus status;
    @Column(name = "total_challenges", nullable = false)
    private int totalChallenges;
    @Column(name = "finished_challenges", nullable = false)
    private int finishedChallenges;
    @Column(name = "correct_count", nullable = false)
    private int correctCount;
    @Column(nullable = false)
    private int score;
    @Column(name = "current_streak", nullable = false)
    private int currentStreak;
    @Column(name = "best_streak", nullable = false)
    private int bestStreak;
    @Column(name = "started_at", nullable = false)
    private Instant startedAt;
    @Column(name = "completed_at")
    private Instant completedAt;
    @Column(name = "active_slot", length = 80)
    private String activeSlot;

    protected OceanQuestRun() {
    }

    public OceanQuestRun(UUID playerId, String missionCode, int totalChallenges, Instant now) {
        this.id = UUID.randomUUID();
        this.playerId = playerId;
        this.missionCode = missionCode;
        this.totalChallenges = totalChallenges;
        this.status = RunStatus.ACTIVE;
        this.startedAt = now;
        this.activeSlot = playerId + ":" + missionCode;
    }

    public boolean isActive() {
        return status == RunStatus.ACTIVE;
    }

    /** Records a closed challenge and finishes the run when it was the last one. Returns true when the run finished. */
    public boolean recordClosed(boolean correct, int points, double passAccuracy, Instant now) {
        if (!isActive())
            throw new InvalidGameStateException("Mission is not active");
        finishedChallenges++;
        if (correct) {
            correctCount++;
            currentStreak++;
            bestStreak = Math.max(bestStreak, currentStreak);
            score += Math.max(0, points);
        } else {
            currentStreak = 0;
        }
        if (finishedChallenges < totalChallenges)
            return false;
        status = correctCount >= Math.ceil(totalChallenges * passAccuracy) ? RunStatus.PASSED
                : RunStatus.FAILED;
        completedAt = now;
        activeSlot = null;
        return true;
    }

    public void abandon(Instant now) {
        if (!isActive())
            throw new InvalidGameStateException("Mission is not active");
        status = RunStatus.ABANDONED;
        completedAt = now;
        activeSlot = null;
    }

    public double accuracy() {
        return finishedChallenges == 0 ? 0 : (double) correctCount / finishedChallenges;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getMissionCode() {
        return missionCode;
    }

    public RunStatus getStatus() {
        return status;
    }

    public int getTotalChallenges() {
        return totalChallenges;
    }

    public int getFinishedChallenges() {
        return finishedChallenges;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public int getScore() {
        return score;
    }

    public int getCurrentStreak() {
        return currentStreak;
    }

    public int getBestStreak() {
        return bestStreak;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}
