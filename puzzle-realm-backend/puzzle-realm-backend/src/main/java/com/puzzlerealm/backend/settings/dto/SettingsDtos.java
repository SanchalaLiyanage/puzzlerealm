package com.puzzlerealm.backend.settings.dto;

import com.puzzlerealm.backend.settings.domain.DifficultyPreference;
import com.puzzlerealm.backend.settings.domain.TextSize;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Wire contracts of the Settings API. Groups mirror the sections of the settings page. */
public final class SettingsDtos {
    private SettingsDtos() {
    }

    public record Appearance(@NotNull TextSize textSize, @NotNull Boolean reducedMotion) {
    }

    public record Gameplay(@NotNull DifficultyPreference preferredDifficulty) {
    }

    public record Notifications(@NotNull Boolean rewardAlerts, @NotNull Boolean leaderboardAlerts,
            @NotNull Boolean weeklyDigest) {
    }

    public record Privacy(@NotNull Boolean showOnLeaderboard) {
    }

    /** Full replacement (PUT): the client always holds the whole document, so there are no partial-update races. */
    public record UpdateSettingsRequest(@NotNull @Valid Appearance appearance,
            @NotNull @Valid Gameplay gameplay,
            @NotNull @Valid Notifications notifications, @NotNull @Valid Privacy privacy) {
    }

    /** {@code updatedAt} is null until the player has saved at least once (the values are then the defaults). */
    public record SettingsResponse(Appearance appearance, Gameplay gameplay, Notifications notifications,
            Privacy privacy, Instant updatedAt) {
    }

    /** The new password follows the registration rule (12-72 characters; 72 is bcrypt's input limit). */
    public record ChangePasswordRequest(@NotBlank @Size(max = 72) String currentPassword,
            @NotBlank @Size(min = 12, max = 72) String newPassword) {
    }
}
