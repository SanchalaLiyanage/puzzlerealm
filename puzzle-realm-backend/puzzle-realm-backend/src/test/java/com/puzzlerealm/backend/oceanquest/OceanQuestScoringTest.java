package com.puzzlerealm.backend.oceanquest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.puzzlerealm.backend.oceanquest.config.OceanQuestProperties;
import com.puzzlerealm.backend.oceanquest.domain.MissionDefinition;
import com.puzzlerealm.backend.oceanquest.domain.OceanQuestScoring;
import com.puzzlerealm.backend.oceanquest.entity.OceanQuestRun;
import com.puzzlerealm.backend.oceanquest.domain.RunStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OceanQuestScoringTest {
    private final OceanQuestProperties props = new OceanQuestProperties(null, 0, 0);
    private final MissionDefinition coral = props.mission("CORAL_FRONTIER");
    private final MissionDefinition abyss = props.mission("ABYSSAL_DEPTHS");

    @Test
    void defaultsMatchTheAssignmentMissions() {
        assertEquals(3, props.missions().size());
        assertEquals(5, coral.challengeCount());
        assertEquals(7, props.mission("TWILIGHT_CURRENT").challengeCount());
        assertEquals(10, abyss.challengeCount());
        assertEquals("CORAL_FRONTIER", props.mission("TWILIGHT_CURRENT").unlockAfter());
        assertThrows(IllegalArgumentException.class, () -> props.mission("NOPE"));
    }

    @Test
    void instantAnswerOnFirstTryEarnsFullBonuses() {
        var b = OceanQuestScoring.score(coral, Duration.ofSeconds(45), 1, 0, 5);
        assertEquals(100, b.base());
        assertEquals(50, b.timeBonus());
        assertEquals(20, b.attemptBonus());
        assertEquals(0, b.streakBonus());
        assertEquals(170, b.total());
    }

    @Test
    void bonusesShrinkWithTimeAttemptsAndStreakIsCapped() {
        var slow = OceanQuestScoring.score(coral, Duration.ZERO, 3, 0, 5);
        assertEquals(100, slow.total());
        assertEquals(25, OceanQuestScoring.score(coral, Duration.ofSeconds(45), 1, 100, 5).streakBonus());
        assertEquals(0, OceanQuestScoring.score(abyss, Duration.ofSeconds(25), 1, 0, 5).attemptBonus()); // one attempt only
    }

    @Test
    void timeFractionIsClamped() {
        assertEquals(1.0, OceanQuestScoring.remainingFraction(coral, Duration.ofMinutes(5)));
        assertEquals(0.0, OceanQuestScoring.remainingFraction(coral, Duration.ofSeconds(-3)));
    }

    @Test
    void runPassesAtSixtyPercentAccuracyAndFreesItsActiveSlot() {
        var run = new OceanQuestRun(UUID.randomUUID(), "CORAL_FRONTIER", 5, Instant.EPOCH);
        run.recordClosed(true, 100, 0.6, Instant.EPOCH);
        run.recordClosed(false, 0, 0.6, Instant.EPOCH);
        run.recordClosed(true, 100, 0.6, Instant.EPOCH);
        run.recordClosed(false, 0, 0.6, Instant.EPOCH);
        assertTrue(run.isActive());
        assertTrue(run.recordClosed(true, 100, 0.6, Instant.EPOCH));
        assertEquals(RunStatus.PASSED, run.getStatus());
        assertEquals(200 + 100, run.getScore());
        assertEquals(1, run.getBestStreak());
    }

    @Test
    void runFailsBelowThresholdAndStreakResetsOnMiss() {
        var run = new OceanQuestRun(UUID.randomUUID(), "CORAL_FRONTIER", 2, Instant.EPOCH);
        run.recordClosed(true, 50, 0.6, Instant.EPOCH);
        run.recordClosed(false, 0, 0.6, Instant.EPOCH);
        assertEquals(RunStatus.FAILED, run.getStatus());
        assertEquals(0, run.getCurrentStreak());
    }
}
