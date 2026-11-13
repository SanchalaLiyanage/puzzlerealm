package com.puzzlerealm.backend.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.entity.User;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.auth.repository.UserRepository;
import com.puzzlerealm.backend.common.exception.IncorrectPasswordException;
import com.puzzlerealm.backend.event.model.SettingsEvents.Updated;
import com.puzzlerealm.backend.event.outbox.DomainEventOutboxService;
import com.puzzlerealm.backend.event.outbox.EventTypes;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import com.puzzlerealm.backend.settings.domain.DifficultyPreference;
import com.puzzlerealm.backend.settings.domain.SettingsValues;
import com.puzzlerealm.backend.settings.domain.TextSize;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.Appearance;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.ChangePasswordRequest;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.Gameplay;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.Notifications;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.Privacy;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.SettingsResponse;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.UpdateSettingsRequest;
import com.puzzlerealm.backend.settings.entity.PlayerSettings;
import com.puzzlerealm.backend.settings.repository.PlayerSettingsRepository;
import com.puzzlerealm.backend.settings.service.SettingsService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Defaults, upsert semantics, the audit event and the password rules. Pure unit tests: no Spring, no database. */
class SettingsServiceTest {
    private static final Instant NOW = Instant.parse("2026-06-10T12:00:00Z");
    private final UUID userId = UUID.randomUUID();
    private final UUID playerId = UUID.randomUUID();
    private final CurrentUserProvider current = mock(CurrentUserProvider.class);
    private final PlayerProfileRepository profiles = mock(PlayerProfileRepository.class);
    private final PlayerSettingsRepository settings = mock(PlayerSettingsRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final DomainEventOutboxService outbox = mock(DomainEventOutboxService.class);
    private final User user = mock(User.class);
    private final SettingsService service = new SettingsService(current, profiles, settings, users, encoder,
            outbox, Clock.fixed(NOW, ZoneOffset.UTC));

    SettingsServiceTest() {
        PlayerProfile profile = mock(PlayerProfile.class);
        when(profile.getId()).thenReturn(playerId);
        when(current.userId()).thenReturn(userId);
        when(profiles.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(profiles.findByIdForUpdate(playerId)).thenReturn(Optional.of(profile));
        when(settings.findById(playerId)).thenReturn(Optional.empty());
        when(users.findById(userId)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(user.getPasswordHash()).thenReturn("stored-hash");
    }

    private static UpdateSettingsRequest request(TextSize size, boolean reduced,
            DifficultyPreference difficulty, boolean showOnBoard) {
        return new UpdateSettingsRequest(new Appearance(size, reduced), new Gameplay(difficulty),
                new Notifications(true, false, true), new Privacy(showOnBoard));
    }

    @Test
    void aPlayerWhoNeverSavedGetsTheDefaultsAndNothingIsWritten() {
        SettingsResponse response = service.get();
        assertEquals(TextSize.MEDIUM, response.appearance().textSize());
        assertFalse(response.appearance().reducedMotion());
        assertEquals(DifficultyPreference.EASY, response.gameplay().preferredDifficulty());
        assertTrue(response.privacy().showOnLeaderboard());
        assertNull(response.updatedAt());
        verify(settings, never()).save(any());
    }

    @Test
    void theFirstSaveInsertsARowUnderTheProfileLockAndAnnouncesWhatChanged() {
        SettingsResponse response = service
                .update(request(TextSize.LARGE, true, DifficultyPreference.HARD, false));

        verify(profiles).findByIdForUpdate(playerId);
        ArgumentCaptor<PlayerSettings> saved = ArgumentCaptor.forClass(PlayerSettings.class);
        verify(settings).save(saved.capture());
        assertEquals(playerId, saved.getValue().getPlayerId());
        assertEquals(TextSize.LARGE, saved.getValue().values().textSize());
        assertEquals(NOW, response.updatedAt());

        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);
        verify(outbox).record(eq(EventTypes.SETTINGS_UPDATED), eq("PlayerSettings"), eq(playerId),
                payload.capture());
        // The event names the groups that changed, never the values.
        assertEquals(List.of("appearance", "gameplay", "notifications", "privacy"),
                ((Updated) payload.getValue()).sections());
    }

    @Test
    void savingTheCurrentValuesAgainUpdatesTheRowButPublishesNoEvent() {
        SettingsValues stored = new SettingsValues(TextSize.SMALL, false, DifficultyPreference.MEDIUM, true,
                false, true, true);
        PlayerSettings row = new PlayerSettings(playerId, stored, NOW.minusSeconds(60));
        when(settings.findById(playerId)).thenReturn(Optional.of(row));

        SettingsResponse response = service
                .update(request(TextSize.SMALL, false, DifficultyPreference.MEDIUM, true));

        assertEquals(NOW, response.updatedAt());
        verify(settings).save(row);
        verify(outbox, never()).record(any(), any(), any(), any());
    }

    @Test
    void onlyTheChangedSectionIsAnnounced() {
        SettingsValues stored = new SettingsValues(TextSize.MEDIUM, false, DifficultyPreference.EASY, true,
                false, true, true);
        when(settings.findById(playerId))
                .thenReturn(Optional.of(new PlayerSettings(playerId, stored, NOW.minusSeconds(60))));

        service.update(request(TextSize.MEDIUM, false, DifficultyPreference.EASY, false));

        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);
        verify(outbox).record(eq(EventTypes.SETTINGS_UPDATED), any(), any(), payload.capture());
        assertEquals(List.of("privacy"), ((Updated) payload.getValue()).sections());
    }

    @Test
    void resetRestoresTheDefaults() {
        SettingsValues custom = new SettingsValues(TextSize.LARGE, true, DifficultyPreference.HARD, false,
                false, true, false);
        when(settings.findById(playerId))
                .thenReturn(Optional.of(new PlayerSettings(playerId, custom, NOW.minusSeconds(60))));

        SettingsResponse response = service.reset();

        assertEquals(TextSize.MEDIUM, response.appearance().textSize());
        assertTrue(response.privacy().showOnLeaderboard());
        verify(outbox).record(eq(EventTypes.SETTINGS_UPDATED), any(), eq(playerId), any());
    }

    @Test
    void aMissingProfileIsReportedAsNotFound() {
        when(profiles.findByUserId(userId)).thenReturn(Optional.empty());
        assertThrows(com.puzzlerealm.backend.common.exception.ResourceNotFoundException.class, service::get);
    }

    @Test
    void changingThePasswordNeedsTheCurrentOneAndStoresOnlyANewHash() {
        when(encoder.matches("old-password-123", "stored-hash")).thenReturn(true);
        when(encoder.matches("new-password-456", "stored-hash")).thenReturn(false);
        when(encoder.encode("new-password-456")).thenReturn("new-hash");

        service.changePassword(new ChangePasswordRequest("old-password-123", "new-password-456"));

        verify(user).changePasswordHash("new-hash", NOW);
        verify(users).save(user);
        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);
        verify(outbox).record(eq(EventTypes.PASSWORD_CHANGED), eq("User"), eq(userId), payload.capture());
        assertFalse(payload.getValue().toString().contains("password-"),
                "the event must never carry a secret");
    }

    @Test
    void aWrongCurrentPasswordChangesNothing() {
        when(encoder.matches("wrong-password-1", "stored-hash")).thenReturn(false);

        assertThrows(IncorrectPasswordException.class, () -> service
                .changePassword(new ChangePasswordRequest("wrong-password-1", "new-password-456")));

        verify(user, never()).changePasswordHash(any(), any());
        verify(outbox, never()).record(any(), any(), any(), any());
    }

    @Test
    void reusingTheCurrentPasswordIsRejected() {
        when(encoder.matches("same-password-123", "stored-hash")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> service
                .changePassword(new ChangePasswordRequest("same-password-123", "same-password-123")));

        verify(user, never()).changePasswordHash(any(), any());
    }
}
