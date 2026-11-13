package com.puzzlerealm.backend.auth.service;

import com.puzzlerealm.backend.auth.domain.AvatarImagePolicy;
import com.puzzlerealm.backend.auth.dto.PlayerIdentityResponse;
import com.puzzlerealm.backend.auth.entity.PlayerAvatar;
import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.repository.PlayerAvatarRepository;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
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
    private final PlayerProfileRepository profiles;
    private final PlayerAvatarRepository avatars;
    private final CurrentUserProvider current;
    private final Clock clock;

    public PlayerAvatarServiceImpl(PlayerProfileRepository profiles, PlayerAvatarRepository avatars,
            CurrentUserProvider current, Clock clock) {
        this.profiles = profiles;
        this.avatars = avatars;
        this.current = current;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PlayerIdentityResponse upload(byte[] bytes) {
        AvatarImagePolicy.Accepted accepted = AvatarImagePolicy.validate(bytes);
        PlayerProfile profile = ownProfile();
        Instant now = clock.instant();
        String hash = sha256(bytes);
        PlayerAvatar avatar = avatars.findById(profile.getId()).orElse(null);
        if (avatar == null)
            avatars.save(new PlayerAvatar(profile.getId(), accepted.contentType(), bytes, hash, now));
        else
            avatar.replace(accepted.contentType(), bytes, hash, now);
        profile.markAvatarUploaded(now);
        return PlayerIdentityServiceImpl.toResponse(profile);
    }

    @Override
    @Transactional
    public PlayerIdentityResponse remove() {
        PlayerProfile profile = ownProfile();
        avatars.deleteById(profile.getId());
        profile.clearUploadedAvatar(clock.instant());
        return PlayerIdentityServiceImpl.toResponse(profile);
    }

    @Override
    @Transactional(readOnly = true)
    public AvatarContent read(String username) {
        PlayerProfile profile = profiles.findByUserUsername(username.toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("Avatar was not found"));
        PlayerAvatar avatar = avatars.findById(profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Avatar was not found"));
        return new AvatarContent(avatar.getData(), avatar.getContentType(), "\"" + avatar.getSha256() + "\"");
    }

    private PlayerProfile ownProfile() {
        return profiles.findByUserId(current.userId())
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
