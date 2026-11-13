package com.puzzlerealm.backend.auth.dto;

/** The verified claims we take from an external provider's ID token / userinfo; nothing else is trusted or stored. */
public record SocialProfile(String provider, String subject, String email, boolean emailVerified,
        String name) {
}
