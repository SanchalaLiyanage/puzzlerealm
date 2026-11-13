package com.puzzlerealm.backend.settings.service;

import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.entity.User;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.auth.repository.UserRepository;
import com.puzzlerealm.backend.common.exception.IncorrectPasswordException;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.event.model.SettingsEvents.PasswordChanged;
import com.puzzlerealm.backend.event.model.SettingsEvents.Updated;
import com.puzzlerealm.backend.event.outbox.DomainEventOutboxService;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import com.puzzlerealm.backend.settings.domain.SettingsValues;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.Appearance;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.ChangePasswordRequest;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.Gameplay;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.Notifications;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.Privacy;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.SettingsResponse;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.UpdateSettingsRequest;
import com.puzzlerealm.backend.settings.entity.PlayerSettings;
import com.puzzlerealm.backend.settings.repository.PlayerSettingsRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Settings use cases. The caller is always the signed-in player (taken from the session, never from a parameter), so one
 * player can never read or change another player's preferences or password.
 */
@Service
public class SettingsService {
    private final CurrentUserProvider current;
    private final PlayerProfileRepository profiles;
    private final PlayerSettingsRepository settings;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final DomainEventOutboxService outbox;
    private final Clock clock;

    public SettingsService(CurrentUserProvider current, PlayerProfileRepository profiles,
            PlayerSettingsRepository settings,
            UserRepository users, PasswordEncoder encoder, DomainEventOutboxService outbox, Clock clock) {
        this.current = current;
        this.profiles = profiles;
        this.settings = settings;
        this.users = users;
        this.encoder = encoder;
        this.outbox = outbox;
        this.clock = clock;
    }

    /** A player who never saved anything gets the defaults; no row is written by a read. */
    @Transactional(readOnly = true)
    public SettingsResponse get() {
        UUID playerId = profile().getId();
        return settings.findById(playerId).map(SettingsService::toResponse)
                .orElseGet(() -> toResponse(SettingsValues.defaults(), null));
    }

    /**
     * Replaces the whole document. The profile row is locked first so two tabs saving at once run one after the other
     * (and cannot both try to insert the first row).
     */
    @Transactional
    public SettingsResponse update(UpdateSettingsRequest request) {
        return save(toValues(request));
    }

    /** Back to the defaults. Stored as a normal save (not a delete) so the audit event and {@code updatedAt} stay truthful. */
    @Transactional
    public SettingsResponse reset() {
        return save(SettingsValues.defaults());
    }

    /**
     * Verifies the current password before accepting a new one, so a hijacked but unattended session cannot lock the
     * owner out. Only the bcrypt hash is stored; neither password is logged or put in the event.
     */
    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = users.findById(current.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Account was not found"));
        if (!encoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new IncorrectPasswordException("Your current password is incorrect");
        }
        if (encoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("The new password must differ from the current one");
        }
        Instant now = clock.instant();
        user.changePasswordHash(encoder.encode(request.newPassword()), now);
        users.save(user);
        outbox.record(EventTypes.PASSWORD_CHANGED, "User", user.getId(),
                new PasswordChanged(user.getId(), profile().getId(), now));
    }

    private SettingsResponse save(SettingsValues next) {
        PlayerProfile player = profile();
        UUID playerId = player.getId();
        profiles.findByIdForUpdate(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found"));
        Instant now = clock.instant();

        PlayerSettings row = settings.findById(playerId).orElse(null);
        SettingsValues before = row == null ? SettingsValues.defaults() : row.values();
        if (row == null)
            row = new PlayerSettings(playerId, next, now);
        else
            row.apply(next, now);
        settings.save(row);

        List<String> changed = before.changedSections(next);
        if (!changed.isEmpty())
            outbox.record(EventTypes.SETTINGS_UPDATED, "PlayerSettings", playerId,
                    new Updated(playerId, changed, now));
        return toResponse(row);
    }

    private PlayerProfile profile() {
        return profiles.findByUserId(current.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found"));
    }

    static SettingsValues toValues(UpdateSettingsRequest r) {
        return new SettingsValues(r.appearance().textSize(), r.appearance().reducedMotion(),
                r.gameplay().preferredDifficulty(),
                r.notifications().rewardAlerts(), r.notifications().leaderboardAlerts(),
                r.notifications().weeklyDigest(), r.privacy().showOnLeaderboard());
    }

    private static SettingsResponse toResponse(PlayerSettings row) {
        return toResponse(row.values(), row.getUpdatedAt());
    }

    static SettingsResponse toResponse(SettingsValues v, Instant updatedAt) {
        return new SettingsResponse(new Appearance(v.textSize(), v.reducedMotion()),
                new Gameplay(v.preferredDifficulty()),
                new Notifications(v.rewardAlerts(), v.leaderboardAlerts(), v.weeklyDigest()),
                new Privacy(v.showOnLeaderboard()), updatedAt);
    }
}
