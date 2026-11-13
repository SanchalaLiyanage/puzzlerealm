package com.puzzlerealm.backend.auth.api;

import com.puzzlerealm.backend.auth.dto.PlayerIdentityResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Player avatar", description = "Profile pictures stored in the database. Writes always apply to the authenticated player.")
@SecurityRequirement(name = "sessionCookie")
@RequestMapping("/api/v1/players")
public interface PlayerAvatarApi {
    @Operation(summary = "Upload or replace my profile picture (JPEG, PNG or WebP, max 2 MB)")
    @PutMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    PlayerIdentityResponse upload(@RequestPart("file") MultipartFile file);

    @Operation(summary = "Remove my uploaded picture and fall back to the built-in avatar")
    @DeleteMapping("/me/avatar")
    PlayerIdentityResponse remove();

    @Operation(summary = "A player's profile picture; supports conditional GET via ETag")
    @GetMapping("/{username}/avatar")
    ResponseEntity<byte[]> read(@PathVariable String username,
            @RequestHeader(value = "If-None-Match", required = false) String ifNoneMatch);
}
