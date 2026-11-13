package com.puzzlerealm.backend.auth.controller;

import com.puzzlerealm.backend.auth.api.PlayerAvatarApi;
import com.puzzlerealm.backend.auth.dto.PlayerIdentityResponse;
import com.puzzlerealm.backend.auth.service.PlayerAvatarService;
import com.puzzlerealm.backend.auth.service.PlayerAvatarService.AvatarContent;
import com.puzzlerealm.backend.common.exception.InvalidAvatarException;
import java.io.IOException;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class PlayerAvatarController implements PlayerAvatarApi {
    private final PlayerAvatarService service;

    public PlayerAvatarController(PlayerAvatarService service) {
        this.service = service;
    }

    @Override
    public PlayerIdentityResponse upload(MultipartFile file) {
        try {
            return service.upload(file.getBytes());
        } catch (IOException e) {
            throw new InvalidAvatarException("The image could not be read. Try a different file.");
        }
    }

    @Override
    public PlayerIdentityResponse remove() {
        return service.remove();
    }

    @Override
    public ResponseEntity<byte[]> read(String username, String ifNoneMatch) {
        AvatarContent avatar = service.read(username);
        // Private cache: the picture is only served to signed-in players. The client appends ?v=<updatedAt>, so a
        // replaced picture gets a new URL and the long max-age can never serve a stale image.
        CacheControl cache = CacheControl.maxAge(Duration.ofDays(7)).cachePrivate();
        if (avatar.etag().equals(ifNoneMatch))
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED).eTag(avatar.etag()).cacheControl(cache)
                    .build();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(avatar.contentType()))
                .eTag(avatar.etag()).cacheControl(cache)
                .header("Content-Disposition", "inline").body(avatar.data());
    }
}
