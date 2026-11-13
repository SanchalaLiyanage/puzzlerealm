package com.puzzlerealm.backend.security;

import java.util.*;
import org.springframework.security.core.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public record AuthenticatedUser(UUID id, String email, String passwordHash, boolean enabled,
        Collection<? extends GrantedAuthority> authorities) implements UserDetails {
    public String getPassword() {
        return passwordHash;
    }

    public String getUsername() {
        return email;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    public static AuthenticatedUser of(UUID id, String email, String hash, boolean enabled, String role) {
        return new AuthenticatedUser(id, email, hash, enabled,
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }
}
