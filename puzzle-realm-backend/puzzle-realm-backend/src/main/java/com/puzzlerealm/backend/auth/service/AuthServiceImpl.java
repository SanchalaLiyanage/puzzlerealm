package com.puzzlerealm.backend.auth.service;

import com.puzzlerealm.backend.auth.dto.AuthResponse;
import com.puzzlerealm.backend.auth.dto.LoginRequest;
import com.puzzlerealm.backend.auth.dto.RegisterRequest;
import com.puzzlerealm.backend.auth.entity.Player;
import com.puzzlerealm.backend.auth.repository.PlayerRepository;
import com.puzzlerealm.backend.event.model.IdentityEvents.UserLoggedInEvent;
import com.puzzlerealm.backend.event.model.IdentityEvents.UserRegisteredEvent;
import com.puzzlerealm.backend.security.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Establishes a player's virtual identity: registration, session login and logout.
 * Failure answers are deliberately generic so responses never reveal whether an account exists.
 */
@Service
public class AuthServiceImpl implements AuthService {
    /** One message for every registration conflict, so the response does not reveal which field clashed. */
    static final String REGISTRATION_REJECTED = "Registration could not be completed. Check your details, or sign in if you already have an account.";

    private final PlayerRepository players;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private final AuthenticationManager manager;
    private final SessionAuthenticationStrategy sessions;
    private final LoginAttemptService attempts;
    private final ApplicationEventPublisher events;
    private final HttpSessionSecurityContextRepository contexts = new HttpSessionSecurityContextRepository();

    public AuthServiceImpl(PlayerRepository players, PasswordEncoder encoder,
            Clock clock,
            AuthenticationManager manager, SessionAuthenticationStrategy sessions,
            LoginAttemptService attempts,
            ApplicationEventPublisher events) {
        this.players = players;
        this.encoder = encoder;
        this.clock = clock;
        this.manager = manager;
        this.sessions = sessions;
        this.attempts = attempts;
        this.events = events;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = normalise(req.email());
        String username = normalise(req.username());
        if (players.existsByEmail(email) || players.existsByUsername(username)) {
            throw new IllegalArgumentException(REGISTRATION_REJECTED);
        }
        Instant now = clock.instant();
        try {
            Player player = players.saveAndFlush(new Player(email, username, encoder.encode(req.password()), now));
            events.publishEvent(
                    new UserRegisteredEvent(UUID.randomUUID(), player.getUserId(), player.getId(), now));
            return response(player);
        } catch (DataIntegrityViolationException race) {
            // Two concurrent sign-ups with the same email or username: the unique constraint wins, same generic answer.
            throw new IllegalArgumentException(REGISTRATION_REJECTED);
        }
    }

    @Override
    public AuthResponse login(LoginRequest req, HttpServletRequest request, HttpServletResponse response) {
        String identifier = normalise(req.identifier());
        // A locked account answers exactly like a wrong password, so lock state is not an existence oracle.
        if (attempts.isLocked(identifier)) {
            throw new BadCredentialsException("Invalid credentials");
        }
        try {
        //UsernamePasswordAuthenticationToken is a Java object used by Spring Security.
            Authentication auth = manager
                    .authenticate(new UsernamePasswordAuthenticationToken(identifier, req.password()));
            sessions.onAuthentication(auth, request, response);
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            contexts.saveContext(context, request, response);

            AuthenticatedUser principal = (AuthenticatedUser) auth.getPrincipal();
            attempts.onSuccess(principal.id());
            Player player = players.findByUserId(principal.id()).orElseThrow();
            events.publishEvent(new UserLoggedInEvent(UUID.randomUUID(), player.getUserId(), clock.instant()));
            return response(player);
        } catch (AuthenticationException ex) {
            attempts.onFailure(identifier);
            throw new BadCredentialsException("Invalid credentials");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse me() {
        return response(players.findByUserId(currentUserId())
                .orElseThrow(() -> new UsernameNotFoundException("Account not found")));
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    private static String normalise(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private UUID currentUserId() {
        return ((AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal())
                .id();
    }

    private AuthResponse response(Player p) {
        return new AuthResponse(p.getUserId(), p.getUsername(), p.getEmail(), p.getId(), p.getDisplayName(),
                p.getRole());
    }
}
