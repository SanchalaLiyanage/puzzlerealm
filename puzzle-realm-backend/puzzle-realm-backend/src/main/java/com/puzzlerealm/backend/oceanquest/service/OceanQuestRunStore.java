package com.puzzlerealm.backend.oceanquest.service;

import com.puzzlerealm.backend.common.exception.InvalidGameStateException;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.event.model.OceanQuestEvents.ChallengeClosed;
import com.puzzlerealm.backend.event.model.OceanQuestEvents.MissionCompleted;
import com.puzzlerealm.backend.event.outbox.DomainEventOutboxService;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.fishgame.domain.FishGamePuzzle;
import com.puzzlerealm.backend.oceanquest.config.OceanQuestProperties;
import com.puzzlerealm.backend.oceanquest.domain.ChallengeStatus;
import com.puzzlerealm.backend.oceanquest.domain.MissionDefinition;
import com.puzzlerealm.backend.oceanquest.domain.OceanQuestScoring;
import com.puzzlerealm.backend.oceanquest.domain.OceanQuestScoring.Breakdown;
import com.puzzlerealm.backend.oceanquest.domain.RunStatus;
import com.puzzlerealm.backend.oceanquest.entity.OceanQuestAttempt;
import com.puzzlerealm.backend.oceanquest.entity.OceanQuestChallenge;
import com.puzzlerealm.backend.oceanquest.entity.OceanQuestRun;
import com.puzzlerealm.backend.oceanquest.repository.OceanQuestAttemptRepository;
import com.puzzlerealm.backend.oceanquest.repository.OceanQuestChallengeRepository;
import com.puzzlerealm.backend.oceanquest.repository.OceanQuestRunRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every Ocean Quest state change happens here, each in one short transaction that first takes a row lock on the run.
 * The Fish API is never called from this class, so no database lock is ever held across an HTTP call.
 */
@Service
public class OceanQuestRunStore {
    /** A run with all of its challenges, as of the end of a transaction. */
    public record Snapshot(OceanQuestRun run, List<OceanQuestChallenge> challenges) {
        public OceanQuestChallenge active() {
            return challenges.stream().filter(OceanQuestChallenge::isActive).findFirst().orElse(null);
        }

        public boolean needsChallenge() {
            return run.isActive() && active() == null
                    && run.getFinishedChallenges() < run.getTotalChallenges();
        }
    }

    public record SubmitOutcome(Snapshot snapshot, OceanQuestChallenge challenge, boolean correct,
            int pointsEarned, Breakdown breakdown) {
    }

    private final OceanQuestRunRepository runs;
    private final OceanQuestChallengeRepository challenges;
    private final OceanQuestAttemptRepository attempts;
    private final OceanQuestProperties properties;
    private final DomainEventOutboxService outbox;
    private final Clock clock;

    public OceanQuestRunStore(OceanQuestRunRepository runs, OceanQuestChallengeRepository challenges,
            OceanQuestAttemptRepository attempts,
            OceanQuestProperties properties, DomainEventOutboxService outbox, Clock clock) {
        this.runs = runs;
        this.challenges = challenges;
        this.attempts = attempts;
        this.properties = properties;
        this.outbox = outbox;
        this.clock = clock;
    }

    /** Starts a mission, or returns the player's existing active run of it, so a double click or refresh never creates two. */
    @Transactional
    public Snapshot startOrResume(UUID playerId, String missionCode) {
        MissionDefinition mission = properties.mission(missionCode);
        var existing = runs.findFirstByPlayerIdAndMissionCodeAndStatus(playerId, mission.code(),
                RunStatus.ACTIVE);
        if (existing.isPresent())
            return snapshot(existing.get());
        if (mission.unlockAfter() != null && !runs.existsByPlayerIdAndMissionCodeAndStatus(playerId,
                mission.unlockAfter(), RunStatus.PASSED)) {
            throw new InvalidGameStateException("Mission is locked");
        }
        return snapshot(runs.saveAndFlush(
                new OceanQuestRun(playerId, mission.code(), mission.challengeCount(), clock.instant())));
    }

    /** Settles any overdue challenge (the server owns the deadline) and reports what the player must do next. */
    @Transactional
    public Snapshot prepare(UUID playerId, UUID runId) {
        OceanQuestRun run = lock(playerId, runId);
        if (run.isActive()) {
            var active = challenges.findByRunIdAndStatus(run.getId(), ChallengeStatus.ACTIVE);
            if (active.isPresent() && active.get().isOverdue(clock.instant()))
                timeOut(run, active.get(), clock.instant());
        }
        return snapshot(run);
    }

    /** Stores a freshly retrieved Fish API puzzle as the next challenge, unless a concurrent request already did. */
    @Transactional
    public Snapshot issue(UUID playerId, UUID runId, FishGamePuzzle puzzle) {
        OceanQuestRun run = lock(playerId, runId);
        if (!run.isActive())
            throw new InvalidGameStateException("Mission is not active");
        Snapshot current = snapshot(run);
        if (!current.needsChallenge())
            return current;
        MissionDefinition mission = properties.mission(run.getMissionCode());
        Instant now = clock.instant();
        OceanQuestChallenge challenge = new OceanQuestChallenge(run.getId(), run.getPlayerId(), run.getFinishedChallenges(),
                puzzle.questionImage().toString(),
                puzzle.fishCount(), puzzle.chestCount(), mission.maxAttempts(), now,
                now.plusSeconds(mission.secondsPerChallenge()));
        challenges.saveAndFlush(challenge);
        return snapshot(run);
    }

    /** Idempotent by requestId: a retry returns the original verdict and never scores or consumes an attempt twice. */
    @Transactional
    public SubmitOutcome submit(UUID playerId, UUID runId, UUID challengeId, UUID requestId, int fishCount) {
        OceanQuestRun run = lock(playerId, runId);
        OceanQuestChallenge challenge = challenges.findByIdAndRunId(challengeId, runId)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge was not found"));
        var prior = attempts.findByChallengeIdAndRequestId(challengeId, requestId);
        if (prior.isPresent()) {
            if (prior.get().getSubmittedFishCount() != fishCount)
                throw new InvalidGameStateException("requestId was reused with a different answer");
            boolean correct = prior.get().isCorrect();
            return new SubmitOutcome(snapshot(run), challenge, correct,
                    correct ? challenge.getEarnedPoints() : 0, null);
        }
        if (!run.isActive() || !challenge.isActive())
            throw new InvalidGameStateException("Challenge is not active");
        Instant now = clock.instant();
        if (challenge.isOverdue(now)) {
            timeOut(run, challenge, now);
            return new SubmitOutcome(snapshot(run), challenge, false, 0, null);
        }
        challenge.useAttempt();
        boolean correct = challenge.getExpectedFishCount() == fishCount;
        attempts.save(new OceanQuestAttempt(challengeId, requestId, challenge.getAttemptsUsed(), fishCount,
                correct, now));
        MissionDefinition mission = properties.mission(run.getMissionCode());
        Duration remaining = Duration.between(now, challenge.getDeadlineAt());
        if (correct) {
            Breakdown breakdown = OceanQuestScoring.score(mission, remaining, challenge.getAttemptsUsed(),
                    run.getCurrentStreak(), properties.maxStreakBonusSteps());
            close(run, challenge, ChallengeStatus.SOLVED, breakdown.total(),
                    OceanQuestScoring.remainingFraction(mission, remaining), now);
            return new SubmitOutcome(snapshot(run), challenge, true, breakdown.total(), breakdown);
        }
        if (challenge.attemptsRemaining() == 0)
            close(run, challenge, ChallengeStatus.FAILED, 0, 0, now);
        return new SubmitOutcome(snapshot(run), challenge, false, 0, null);
    }

    @Transactional
    public Snapshot abandon(UUID playerId, UUID runId) {
        OceanQuestRun run = lock(playerId, runId);
        run.abandon(clock.instant());
        // The unfinished picture is retired without scoring or events: abandoning is not a failure.
        challenges.findByRunIdAndStatus(run.getId(), ChallengeStatus.ACTIVE)
                .ifPresent(c -> c.close(ChallengeStatus.FAILED, 0, clock.instant()));
        return snapshot(run);
    }

    /** Closes challenges whose deadline passed while the player was away, so timeouts are recorded and published on time. */
    @Transactional
    public int sweepExpired(int limit) {
        Instant now = clock.instant();
        int closed = 0;
        for (OceanQuestChallenge stale : challenges.findOverdue(now, PageRequest.of(0, limit))) {
            OceanQuestRun run = runs.findByIdForUpdate(stale.getRunId()).orElse(null);
            OceanQuestChallenge challenge = challenges.findById(stale.getId()).orElse(null);
            if (run == null || challenge == null || !challenge.isOverdue(now) || !run.isActive())
                continue;
            timeOut(run, challenge, now);
            closed++;
        }
        return closed;
    }

    private void timeOut(OceanQuestRun run, OceanQuestChallenge challenge, Instant now) {
        close(run, challenge, ChallengeStatus.TIMED_OUT, 0, 0, now);
    }

    private void close(OceanQuestRun run, OceanQuestChallenge challenge, ChallengeStatus outcome, int points,
            double timeFraction, Instant now) {
        challenge.close(outcome, points, now);
        boolean finished = run.recordClosed(outcome == ChallengeStatus.SOLVED, points,
                properties.passAccuracy(), now);
        String type = switch (outcome) {
        case SOLVED -> EventTypes.OCEAN_QUEST_CHALLENGE_SOLVED;
        case FAILED -> EventTypes.OCEAN_QUEST_CHALLENGE_FAILED;
        default -> EventTypes.OCEAN_QUEST_CHALLENGE_TIMED_OUT;
        };
        outbox.record(type, "OceanQuestRun", run.getId(),
                new ChallengeClosed(UUID.randomUUID(), run.getId(), challenge.getId(), run.getPlayerId(),
                        run.getMissionCode(), outcome.name(), points, run.getCurrentStreak(), timeFraction,
                        now));
        if (finished) {
            boolean passed = run.getStatus() == RunStatus.PASSED;
            outbox.record(EventTypes.OCEAN_QUEST_MISSION_COMPLETED, "OceanQuestRun", run.getId(),
                    new MissionCompleted(UUID.randomUUID(), run.getId(),
                            run.getPlayerId(), run.getMissionCode(), passed,
                            run.getCorrectCount() == run.getTotalChallenges(), run.getScore(),
                            run.getCorrectCount(), run.getTotalChallenges(), run.getBestStreak(), now));
        }
    }

    private OceanQuestRun lock(UUID playerId, UUID runId) {
        return runs.findByIdAndPlayerIdForUpdate(runId, playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Mission run was not found"));
    }

    private Snapshot snapshot(OceanQuestRun run) {
        return new Snapshot(run, challenges.findByRunIdOrderByPositionAsc(run.getId()));
    }
}
