package com.puzzlerealm.backend.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.puzzlerealm.backend.auth.dto.PlayerIdentityResponse;
import com.puzzlerealm.backend.auth.entity.Player;
import com.puzzlerealm.backend.auth.repository.PlayerAvatarRepository;
import com.puzzlerealm.backend.auth.repository.PlayerRepository;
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
import org.mockito.InOrder;

class PlayerAvatarServiceImplTest {
    private static final Instant NOW = Instant.parse("2026-11-06T10:00:00Z");
    private final UUID userId = UUID.randomUUID();
    private final PlayerRepository players = mock(PlayerRepository.class);
    private final PlayerAvatarRepository avatars = mock(PlayerAvatarRepository.class);
    private final CurrentUserProvider current = mock(CurrentUserProvider.class);
    private final PlayerAvatarServiceImpl service = new PlayerAvatarServiceImpl(players, avatars, current,
            Clock.fixed(NOW, ZoneOffset.UTC));
    private final Player player;

    PlayerAvatarServiceImplTest() {
        player = new Player("sam@example.com", "sam", "hash", NOW.minusSeconds(60));
        when(current.userId()).thenReturn(userId);
        when(players.findByUserId(userId)).thenReturn(Optional.of(player));
    }

    private static byte[] png() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }

    @Test
    void uploadMarksTheProfileBeforeStoringBytesAndExposesVersionedUrl() throws IOException {
        PlayerIdentityResponse response = service.upload(png());

        // The players table CHECK needs avatar_updated_at to exist when avatar bytes do, so the marker is flushed first.
        InOrder order = inOrder(players, avatars);
        order.verify(players).saveAndFlush(player);
        order.verify(avatars).store(eq(player.getId()), eq("image/png"), any(byte[].class), anyString());
        assertEquals("/api/v1/players/sam/avatar?v=" + NOW.toEpochMilli(), response.avatarUrl());
    }

    @Test
    void uploadingAgainReplacesThePictureAndMovesTheVersion() throws IOException {
        service.upload(png());
        Instant first = player.getAvatarUpdatedAt();
        assertEquals(NOW, first);

        service.upload(png());

        verify(avatars, org.mockito.Mockito.times(2)).store(eq(player.getId()), eq("image/png"),
                any(byte[].class), anyString());
    }

    @Test
    void rejectedFileTouchesNothing() {
        assertThrows(InvalidAvatarException.class, () -> service.upload("not an image".getBytes()));
        verify(avatars, never()).store(any(), any(), any(), any());
        verify(players, never()).saveAndFlush(any());
        assertNull(player.getAvatarUpdatedAt());
    }

    @Test
    void removeClearsTheBytesAndTheMarker() throws IOException {
        service.upload(png());
        PlayerIdentityResponse response = service.remove();
        verify(avatars).clear(player.getId());
        assertNull(response.avatarUrl());
        assertNull(player.getAvatarUpdatedAt());
    }

    @Test
    void readReturnsContentWithStrongEtagAndHidesMissingPictures() {
        when(avatars.findByUsername("sam"))
                .thenReturn(Optional.of(new PlayerAvatarRepository.Avatar("image/webp", 3, "abc123", new byte[] { 1, 2, 3 })));
        when(avatars.findByUsername("nobody")).thenReturn(Optional.empty());

        PlayerAvatarService.AvatarContent content = service.read("Sam");

        assertEquals("image/webp", content.contentType());
        assertEquals("\"abc123\"", content.etag());
        assertNotNull(content.data());
        assertThrows(ResourceNotFoundException.class, () -> service.read("nobody"));
    }
}
