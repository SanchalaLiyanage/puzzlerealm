package com.puzzlerealm.backend.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.puzzlerealm.backend.settings.domain.DifficultyPreference;
import com.puzzlerealm.backend.settings.domain.SettingsValues;
import com.puzzlerealm.backend.settings.domain.TextSize;
import java.util.List;
import org.junit.jupiter.api.Test;

class SettingsValuesTest {
    private final SettingsValues base = SettingsValues.defaults();

    @Test
    void defaultsAreSafeAndVisible() {
        assertEquals(TextSize.MEDIUM, base.textSize());
        assertEquals(DifficultyPreference.EASY, base.preferredDifficulty());
        assertTrue(base.showOnLeaderboard());
        assertTrue(base.rewardAlerts());
    }

    @Test
    void identicalSnapshotsHaveNoChangedSections() {
        assertTrue(base.changedSections(SettingsValues.defaults()).isEmpty());
    }

    @Test
    void eachGroupIsDetectedIndependently() {
        assertEquals(List.of("appearance"), base.changedSections(new SettingsValues(TextSize.LARGE, false,
                DifficultyPreference.EASY, true, true, false, true)));
        assertEquals(List.of("appearance"), base.changedSections(new SettingsValues(TextSize.MEDIUM, true,
                DifficultyPreference.EASY, true, true, false, true)));
        assertEquals(List.of("gameplay"), base.changedSections(new SettingsValues(TextSize.MEDIUM, false,
                DifficultyPreference.HARD, true, true, false, true)));
        assertEquals(List.of("notifications"), base.changedSections(new SettingsValues(TextSize.MEDIUM, false,
                DifficultyPreference.EASY, true, true, true, true)));
        assertEquals(List.of("privacy"), base.changedSections(new SettingsValues(TextSize.MEDIUM, false,
                DifficultyPreference.EASY, true, true, false, false)));
    }
}
