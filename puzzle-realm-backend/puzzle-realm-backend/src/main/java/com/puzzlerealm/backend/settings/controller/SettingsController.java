package com.puzzlerealm.backend.settings.controller;

import com.puzzlerealm.backend.settings.dto.SettingsDtos.ChangePasswordRequest;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.SettingsResponse;
import com.puzzlerealm.backend.settings.dto.SettingsDtos.UpdateSettingsRequest;
import com.puzzlerealm.backend.settings.service.SettingsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Settings", description = "Preferences and credentials of the signed-in player. The player is always taken from the session.")
@SecurityRequirement(name = "sessionCookie")
@RestController
@RequestMapping("/api/v1/settings")
public class SettingsController {
    private final SettingsService service;

    public SettingsController(SettingsService service) {
        this.service = service;
    }

    @Operation(summary = "Read preferences (defaults until the first save)")
    @GetMapping
    public SettingsResponse get() {
        return service.get();
    }

    @Operation(summary = "Replace all preferences")
    @PutMapping
    public SettingsResponse update(@Valid @RequestBody UpdateSettingsRequest request) {
        return service.update(request);
    }

    @Operation(summary = "Restore the default preferences")
    @DeleteMapping
    public SettingsResponse reset() {
        return service.reset();
    }

    /** 400 with code INCORRECT_PASSWORD when the current password is wrong. Shares the strict credential rate limit. */
    @Operation(summary = "Change the account password")
    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        service.changePassword(request);
    }
}
