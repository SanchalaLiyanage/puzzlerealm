package com.puzzlerealm.backend.oceanquest.config;

import com.puzzlerealm.backend.game.domain.Difficulty;
import com.puzzlerealm.backend.oceanquest.domain.MissionDefinition;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuration under app.ocean-quest: every mission rule is configurable, with the three assignment missions as defaults. */
@ConfigurationProperties("app.ocean-quest")
public record OceanQuestProperties(List<MissionDefinition> missions, double passAccuracy,
        int maxStreakBonusSteps) {
    public OceanQuestProperties {
        if (missions == null || missions.isEmpty()) {
            missions = List.of(
                    new MissionDefinition("CORAL_FRONTIER", "Coral Frontier",
                            "Sunlit shallows where every count is a gentle start.", Difficulty.EASY, 5, 45, 3,
                            100, null),
                    new MissionDefinition("TWILIGHT_CURRENT", "Twilight Current",
                            "Fading light, faster currents, fewer second chances.", Difficulty.MEDIUM, 7, 35,
                            2, 150, "CORAL_FRONTIER"),
                    new MissionDefinition("ABYSSAL_DEPTHS", "Abyssal Depths",
                            "One look, one answer. Only steady eyes survive here.", Difficulty.HARD, 10, 25,
                            1, 200, "TWILIGHT_CURRENT"));
        }
        if (passAccuracy <= 0 || passAccuracy > 1)
            passAccuracy = 0.6;
        if (maxStreakBonusSteps <= 0)
            maxStreakBonusSteps = 5;
        missions = List.copyOf(missions);
    }

    public MissionDefinition mission(String code) {
        return missions.stream().filter(m -> m.code().equalsIgnoreCase(code)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown mission"));
    }
}
