package com.puzzlerealm.backend.security;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.util.StringUtils;

/**
 * Registers Google as an OpenID Connect provider only when its client id is configured, so a deployment without
 * OAuth keys still starts and simply offers password sign-in. No secret lives in source: credentials come from
 * {@code GOOGLE_CLIENT_ID}/{@code GOOGLE_CLIENT_SECRET}.
 */
@Configuration
public class OAuthClientConfig {
    public static final String GOOGLE = "google";

    @Bean
    @ConditionalOnExpression("!'${app.oauth.google.client-id:}'.isBlank()")
    ClientRegistrationRepository clientRegistrationRepository(
            @Value("${app.oauth.google.client-id:}") String googleId,
            @Value("${app.oauth.google.client-secret:}") String googleSecret) {
        List<ClientRegistration> registrations = new ArrayList<>();
        if (StringUtils.hasText(googleId)) {
            registrations.add(CommonOAuth2Provider.GOOGLE.getBuilder(GOOGLE)
                    .clientId(googleId).clientSecret(googleSecret)
                    .scope("openid", "profile", "email").build());
        }
        return new InMemoryClientRegistrationRepository(registrations);
    }
}
