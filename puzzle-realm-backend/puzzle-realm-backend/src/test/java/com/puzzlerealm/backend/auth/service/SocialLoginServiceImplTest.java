package com.puzzlerealm.backend.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.puzzlerealm.backend.auth.dto.SocialProfile;
import com.puzzlerealm.backend.auth.entity.ExternalIdentity;
import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.entity.User;
import com.puzzlerealm.backend.auth.repository.ExternalIdentityRepository;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.auth.repository.UserRepository;
import com.puzzlerealm.backend.auth.service.SocialLoginException.Reason;
import com.puzzlerealm.backend.event.model.IdentityEvents.UserLoggedInEvent;
import com.puzzlerealm.backend.event.model.IdentityEvents.UserRegisteredEvent;
import com.puzzlerealm.backend.security.AuthenticatedUser;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

class SocialLoginServiceImplTest {
    private final ExternalIdentityRepository identities = mock(ExternalIdentityRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final PlayerProfileRepository profiles = mock(PlayerProfileRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<ClientRegistrationRepository> registrations = mock(ObjectProvider.class);
    private final SocialLoginServiceImpl service = new SocialLoginServiceImpl(registrations, identities,
            users, profiles,
            encoder, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC), events);

    private static SocialProfile google(String email, boolean verified, String name) {
        return new SocialProfile("google", "sub-1", email, verified, name);
    }

    private void stubPersistence() {
        when(encoder.encode(any())).thenReturn("unusable-hash");
        when(users.saveAndFlush(any(User.class))).thenAnswer(i -> i.getArgument(0));
        when(profiles.save(any(PlayerProfile.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void firstSignInCreatesAccountProfileAndLink() {
        stubPersistence();
        AuthenticatedUser result = service.signIn(google("Ada@Example.com", true, "Ada Lovelace"));

        assertEquals("ada@example.com", result.email());
        verify(identities).save(any(ExternalIdentity.class));
        verify(events).publishEvent(any(UserRegisteredEvent.class));
        verify(events).publishEvent(any(UserLoggedInEvent.class));
        verify(encoder).encode(any()); // password is random and never revealed
    }

    @Test
    void generatedPasswordIsAcceptedByTheRealBcryptEncoder() {
        // Regression: BCrypt refuses inputs over 72 bytes, which a mocked encoder cannot catch.
        PasswordEncoder real = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(4);
        SocialLoginServiceImpl realService = new SocialLoginServiceImpl(registrations, identities, users,
                profiles,
                real, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC), events);
        when(users.saveAndFlush(any(User.class))).thenAnswer(i -> i.getArgument(0));
        when(profiles.save(any(PlayerProfile.class))).thenAnswer(i -> i.getArgument(0));

        AuthenticatedUser result = realService.signIn(google("new@example.com", true, "New Player"));
        assertTrue(result.passwordHash().startsWith("$2"));
    }

    @Test
    void returningPlayerIsMatchedBySubjectNotEmail() {
        User existing = new User("old@example.com", "ada", "hash", Instant.EPOCH);
        when(identities.findByProviderAndSubject("google", "sub-1"))
                .thenReturn(Optional
                        .of(new ExternalIdentity(existing.getId(), "google", "sub-1", Instant.EPOCH)));
        when(users.findById(existing.getId())).thenReturn(Optional.of(existing));

        AuthenticatedUser result = service.signIn(google("renamed@example.com", true, "Ada"));

        assertEquals(existing.getId(), result.id());
        verify(users, never()).saveAndFlush(any());
        verify(events).publishEvent(any(UserLoggedInEvent.class));
    }

    @Test
    void emailOfAnExistingAccountIsNeverAutoLinked() {
        when(users.existsByEmail("ada@example.com")).thenReturn(true);
        SocialLoginException ex = assertThrows(SocialLoginException.class,
                () -> service.signIn(google("ada@example.com", true, "Ada")));
        assertEquals(Reason.EMAIL_IN_USE, ex.reason());
        verify(identities, never()).save(any());
    }

    @Test
    void unverifiedOrMissingEmailIsRefused() {
        assertEquals(Reason.EMAIL_UNVERIFIED,
                assertThrows(SocialLoginException.class,
                        () -> service.signIn(google("a@example.com", false, "A"))).reason());
        assertEquals(Reason.EMAIL_UNAVAILABLE,
                assertThrows(SocialLoginException.class, () -> service.signIn(google(null, true, "A")))
                        .reason());
    }

    @Test
    void disabledAccountCannotSignIn() {
        User disabled = mock(User.class);
        when(disabled.isEnabled()).thenReturn(false);
        java.util.UUID id = java.util.UUID.randomUUID();
        when(identities.findByProviderAndSubject("google", "sub-1"))
                .thenReturn(Optional.of(new ExternalIdentity(id, "google", "sub-1", Instant.EPOCH)));
        when(users.findById(id)).thenReturn(Optional.of(disabled));

        assertEquals(Reason.ACCOUNT_DISABLED,
                assertThrows(SocialLoginException.class,
                        () -> service.signIn(google("a@example.com", true, "A"))).reason());
        verify(events, never()).publishEvent(any(UserLoggedInEvent.class));
    }

    @Test
    void usernamesAreSanitisedAndDeduplicated() {
        assertEquals("ada_lovelace", SocialLoginServiceImpl.sanitise("  Ada Lovelace! "));
        assertEquals("", SocialLoginServiceImpl.sanitise("日本語"));
        assertTrue(SocialLoginServiceImpl.sanitise("x".repeat(60)).length() <= 24);

        stubPersistence();
        when(users.existsByUsername("ada_lovelace")).thenReturn(true);
        service.signIn(google("ada@example.com", true, "Ada Lovelace"));
        verify(users).saveAndFlush(
                org.mockito.ArgumentMatchers.argThat(u -> u.getUsername().matches("ada_lovelace_\\d{4}")));
    }
}
