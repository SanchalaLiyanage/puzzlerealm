package com.puzzlerealm.backend.auth.api;

import com.puzzlerealm.backend.auth.dto.*;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@Tag(name = "Authentication", description = "Registration, server-side session login/logout, and CSRF token bootstrap.")
@RequestMapping("/api/v1/auth")
public interface AuthApi {
    @Operation(summary = "Acquire CSRF cookie")
    @GetMapping("/csrf")
    ResponseEntity<Void> csrf(HttpServletRequest request);

    @Operation(summary = "Register a player")
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    AuthResponse register(@Valid @RequestBody RegisterRequest request);

    @Operation(summary = "Log in and establish a server-side session")
    @PostMapping("/login")
    AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest,
            HttpServletResponse servletResponse);

    @Operation(summary = "List configured social sign-in providers (begin sign-in at GET /oauth2/authorization/{provider})")
    @GetMapping("/providers")
    SocialProvidersResponse providers();

    @Operation(summary = "Get the authenticated account", security = @SecurityRequirement(name = "sessionCookie"))
    @GetMapping("/me")
    AuthResponse me();

    @Operation(summary = "Invalidate the current session", security = @SecurityRequirement(name = "sessionCookie"))
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(HttpServletRequest request, HttpServletResponse response);
}
