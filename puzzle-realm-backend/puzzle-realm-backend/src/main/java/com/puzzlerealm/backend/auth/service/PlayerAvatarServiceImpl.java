package com.puzzlerealm.backend.auth.service;

import com.puzzlerealm.backend.auth.domain.AvatarImagePolicy;
import com.puzzlerealm.backend.auth.dto.PlayerIdentityResponse;
import com.puzzlerealm.backend.auth.entity.Player;
import com.puzzlerealm.backend.auth.repository.PlayerAvatarRepository;
import com.puzzlerealm.backend.auth.repository.PlayerRepository;
import com.puzzlerealm.backend.common.exception.ResourceNotFoundException;
import com.puzzlerealm.backend.security.CurrentUserProvider;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlayerAvatarServiceImpl implements PlayerAvatarService {
    private final PlayerRepository players;
    private final PlayerAvatarRepository avatars;
    private final CurrentUserProvider current;
    private final Clock clock;

    public PlayerAvatarServiceImpl(PlayerRepository players, PlayerAvatarRepository avatars,
            CurrentUserProvider current, Clock clock) {
        this.players = players;
        this.avatars = avatars;
        this.current = current;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PlayerIdentityResponse upload(byte[] bytes) {
        AvatarImagePolicy.Accepted accepted = AvatarImagePolicy.validate(bytes);
        Player player = ownPlayer();
        Instant now = clock.instant();
        // The marker is flushed first: the players.avatar CHECK requires it whenever avatar bytes exist.
        player.markAvatarUploaded(now);
        players.saveAndFlush(player);
        avatars.store(player.getId(), accepted.contentType(), bytes, sha256(bytes));
        return PlayerIdentityServiceImpl.toResponse(player);
    }

    @Override
    @Transactional
    public PlayerIdentityResponse remove() {
        Player player = ownPlayer();
        avatars.clear(player.getId());
        player.clearUploadedAvatar(clock.instant());
        return PlayerIdentityServiceImpl.toResponse(player);
    }

    @Override
    @Transactional(readOnly = true)
    public AvatarContent read(String username) {
        PlayerAvatarRepository.Avatar avatar = avatars.findByUsername(username.toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("Avatar was not found"));
        return new AvatarContent(avatar.data(), avatar.contentType(), "\"" + avatar.sha256() + "\"");
    }

    private Player ownPlayer() {
        return players.findByUserId(current.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Player profile was not found"));
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
