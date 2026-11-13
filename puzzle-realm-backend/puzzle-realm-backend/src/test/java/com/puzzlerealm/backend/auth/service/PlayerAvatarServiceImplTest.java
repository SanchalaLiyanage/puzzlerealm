package com.puzzlerealm.backend.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.puzzlerealm.backend.auth.dto.PlayerIdentityResponse;
import com.puzzlerealm.backend.auth.entity.PlayerAvatar;
import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.entity.User;
import com.puzzlerealm.backend.auth.repository.PlayerAvatarRepository;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.common.exception.InvalidAvatarException;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Ownership, replace-vs-create and removal semantics. Pure unit tests: no Spring, no database. */
class PlayerAvatarServiceImplTest {
    private static final Instant NOW = Instant.parse("2026-11-06T10:00:00Z");
    private final UUID userId = UUID.randomUUID();
    private final PlayerProfileRepository profiles = mock(PlayerProfileRepository.class);
    private final PlayerAvatarRepository avatars = mock(PlayerAvatarRepository.class);
    private final CurrentUserProvider current = mock(CurrentUserProvider.class);
    private final PlayerAvatarServiceImpl service = new PlayerAvatarServiceImpl(profiles, avatars, current,
            Clock.fixed(NOW, ZoneOffset.UTC));
    private final PlayerProfile profile;

    PlayerAvatarServiceImplTest() {
        User user = mock(User.class);
        when(user.getUsername()).thenReturn("sam");
        profile = new PlayerProfile(user, NOW.minusSeconds(60));
        when(current.userId()).thenReturn(userId);
        when(profiles.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(profiles.findByUserUsername("sam")).thenReturn(Optional.of(profile));
    }

    private static byte[] png() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }

    @Test
    void firstUploadStoresPictureAndExposesVersionedUrl() throws IOException {
        when(avatars.findById(profile.getId())).thenReturn(Optional.empty());
        PlayerIdentityResponse response = service.upload(png());
        verify(avatars).save(any(PlayerAvatar.class));
        assertEquals("/api/v1/players/sam/avatar?v=" + NOW.toEpochMilli(), response.avatarUrl());
    }

    @Test
    void secondUploadReplacesTheExistingRowInsteadOfInserting() throws IOException {
        PlayerAvatar existing = new PlayerAvatar(profile.getId(), "image/png", new byte[] { 1 }, "old",
                NOW.minusSeconds(30));
        when(avatars.findById(profile.getId())).thenReturn(Optional.of(existing));
        service.upload(png());
        verify(avatars, never()).save(any());
        assertEquals(NOW, existing.getUpdatedAt());
        assertTrue(existing.getSizeBytes() > 1);
    }

    @Test
    void rejectedFileTouchesNothing() {
        assertThrows(InvalidAvatarException.class, () -> service.upload("not an image".getBytes()));
        verify(avatars, never()).save(any());
        assertNull(profile.getAvatarUpdatedAt());
    }

    @Test
    void removeDeletesRowAndClearsTheMarker() throws IOException {
        when(avatars.findById(profile.getId())).thenReturn(Optional.empty());
        service.upload(png());
        PlayerIdentityResponse response = service.remove();
        verify(avatars).deleteById(profile.getId());
        assertNull(response.avatarUrl());
    }

    @Test
    void readReturnsContentWithStrongEtagAndHidesMissingPictures() {
        PlayerAvatar stored = new PlayerAvatar(profile.getId(), "image/webp", new byte[] { 1, 2, 3 },
                "abc123", NOW);
        when(avatars.findById(profile.getId())).thenReturn(Optional.of(stored));
        PlayerAvatarService.AvatarContent content = service.read("Sam");
        assertEquals("image/webp", content.contentType());
        assertEquals("\"abc123\"", content.etag());
        assertNotNull(content.data());

        when(avatars.findById(profile.getId())).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.read("sam"));
        assertThrows(ResourceNotFoundException.class, () -> service.read("nobody"));
    }
}
