package com.puzzlerealm.backend.auth.service;

import com.puzzlerealm.backend.auth.dto.*;
import jakarta.servlet.http.*;

public interface AuthService {
    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request, HttpServletRequest servletRequest,
            HttpServletResponse servletResponse);

    AuthResponse me();

    void logout(HttpServletRequest request, HttpServletResponse response);
}
