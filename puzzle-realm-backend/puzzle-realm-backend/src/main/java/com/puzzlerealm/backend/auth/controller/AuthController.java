package com.puzzlerealm.backend.auth.controller;

import com.puzzlerealm.backend.auth.api.AuthApi;
import com.puzzlerealm.backend.auth.dto.*;
import com.puzzlerealm.backend.auth.service.AuthService;
import com.puzzlerealm.backend.auth.service.SocialLoginService;
import jakarta.servlet.http.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuthController implements AuthApi {
    private final AuthService service;
    private final SocialLoginService social;

    public AuthController(AuthService service, SocialLoginService social) {
        this.service = service;
        this.social = social;
    }

    public SocialProvidersResponse providers() {
        return new SocialProvidersResponse(social.enabledProviders());
    }

    public ResponseEntity<Void> csrf(HttpServletRequest request) {
        CsrfToken token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        if (token != null)
            token.getToken();
        return ResponseEntity.noContent().build();
    }

    public AuthResponse register(RegisterRequest r) {
        return service.register(r);
    }

    public AuthResponse login(LoginRequest r, HttpServletRequest q, HttpServletResponse s) {
        return service.login(r, q, s);
    }

    public AuthResponse me() {
        return service.me();
    }

    public void logout(HttpServletRequest q, HttpServletResponse s) {
        service.logout(q, s);
    }
}
