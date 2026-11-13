package com.puzzlerealm.backend.auth.service;

import com.puzzlerealm.backend.auth.dto.PlayerIdentityResponse;

/** Upload, replace, remove and serve profile pictures. Writes always target the authenticated player. */
public interface PlayerAvatarService {
    /** The stored picture; {@code etag} is a strong validator (content hash) used for conditional GETs. */
    record AvatarContent(byte[] data, String contentType, String etag) {
    }

    PlayerIdentityResponse upload(byte[] bytes);

    PlayerIdentityResponse remove();

    /** Throws ResourceNotFoundException when the player does not exist or has no uploaded picture. */
    AvatarContent read(String username);
}
