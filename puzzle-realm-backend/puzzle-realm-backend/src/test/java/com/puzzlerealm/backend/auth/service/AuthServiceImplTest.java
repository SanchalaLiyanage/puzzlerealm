package com.puzzlerealm.backend.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.puzzlerealm.backend.auth.dto.LoginRequest;
import com.puzzlerealm.backend.auth.dto.RegisterRequest;
import com.puzzlerealm.backend.auth.entity.PlayerProfile;
import com.puzzlerealm.backend.auth.entity.User;
import com.puzzlerealm.backend.auth.repository.PlayerProfileRepository;
import com.puzzlerealm.backend.auth.repository.UserRepository;
import com.puzzlerealm.backend.event.model.IdentityEvents.UserRegisteredEvent;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;

class AuthServiceImplTest {
    private final UserRepository users = mock(UserRepository.class);
    private final PlayerProfileRepository profiles = mock(PlayerProfileRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final AuthenticationManager manager = mock(AuthenticationManager.class);
    private final LoginAttemptService attempts = mock(LoginAttemptService.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final AuthServiceImpl service = new AuthServiceImpl(users, profiles, encoder,
            Clock.fixed(Instant.EPOCH, ZoneOffset.UTC), manager, mock(SessionAuthenticationStrategy.class),
            attempts, events);

    private static RegisterRequest request() {
        return new RegisterRequest("Alice@Example.com", "alice", "a-very-long-password");
    }

    @Test
    void duplicateEmailAndDuplicateUsernameGiveTheSameAnswer() {
        when(users.existsByEmail("alice@example.com")).thenReturn(true);
        String emailClash = assertThrows(IllegalArgumentException.class, () -> service.register(request()))
                .getMessage();

        when(users.existsByEmail("alice@example.com")).thenReturn(false);
        when(users.existsByUsername("alice")).thenReturn(true);
        String usernameClash = assertThrows(IllegalArgumentException.class, () -> service.register(request()))
                .getMessage();

        assertEquals(emailClash, usernameClash);
        assertEquals(AuthServiceImpl.REGISTRATION_REJECTED, emailClash);
    }

    @Test
    void successfulRegistrationPublishesIdentityEventWithoutSecrets() {
        when(encoder.encode("a-very-long-password")).thenReturn("hashed");
        when(users.saveAndFlush(any(User.class))).thenAnswer(i -> i.getArgument(0));
        when(profiles.save(any(PlayerProfile.class))).thenAnswer(i -> i.getArgument(0));

        service.register(request());

        ArgumentCaptor<Object> published = ArgumentCaptor.forClass(Object.class);
        verify(events).publishEvent(published.capture());
        assertTrue(published.getValue() instanceof UserRegisteredEvent);
        String text = published.getValue().toString();
        assertFalse(text.contains("hashed") || text.contains("example.com"));
    }

    @Test
    void lockedAccountIsRejectedWithoutTouchingAuthentication() {
        when(attempts.isLocked("alice")).thenReturn(true);

        assertThrows(BadCredentialsException.class,
                () -> service.login(new LoginRequest("Alice", "whatever-password"), null, null));

        verify(manager, never()).authenticate(any());
    }

    @Test
    void failedLoginIsCountedAndAnswersGenerically() {
        when(manager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        var ex = assertThrows(BadCredentialsException.class,
                () -> service.login(new LoginRequest("alice", "wrong-password-x"), null, null));

        assertEquals("Invalid credentials", ex.getMessage());
        verify(attempts).onFailure("alice");
    }
}
