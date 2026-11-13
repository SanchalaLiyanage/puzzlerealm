package com.puzzlerealm.backend.auth.service;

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
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Maps an external OpenID Connect identity onto a local player account.
 *
 * <p>Matching is by the provider's immutable {@code (provider, subject)} pair, never by e-mail. A first-time
 * sign-in whose e-mail already belongs to another account is refused rather than linked: password sign-up does
 * not verify e-mail ownership, so auto-linking would let someone pre-register a victim's address and take over
 * their social account. Social accounts get an unusable random password hash, so password login cannot reach them.
 */
@Service
public class SocialLoginServiceImpl implements SocialLoginService {
    private static final int MAX_USERNAME = 32;
    private static final int BASE_USERNAME = 24;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ObjectProvider<ClientRegistrationRepository> registrations;
    private final ExternalIdentityRepository identities;
    private final UserRepository users;
    private final PlayerProfileRepository profiles;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public SocialLoginServiceImpl(ObjectProvider<ClientRegistrationRepository> registrations,
            ExternalIdentityRepository identities, UserRepository users, PlayerProfileRepository profiles,
            PasswordEncoder encoder, Clock clock, ApplicationEventPublisher events) {
        this.registrations = registrations;
        this.identities = identities;
        this.users = users;
        this.profiles = profiles;
        this.encoder = encoder;
        this.clock = clock;
        this.events = events;
    }

    @Override
    public List<String> enabledProviders() {
        List<String> ids = new ArrayList<>();
        ClientRegistrationRepository repository = registrations.getIfAvailable();
        if (repository instanceof Iterable<?> all) {
            for (Object registration : all) {
                ids.add(((ClientRegistration) registration).getRegistrationId());
            }
        }
        return List.copyOf(ids);
    }

    @Override
    @Transactional
    public AuthenticatedUser signIn(SocialProfile profile) {
        Instant now = clock.instant();
        User user = identities.findByProviderAndSubject(profile.provider(), profile.subject())
                .flatMap(link -> users.findById(link.getUserId()))
                .orElseGet(() -> register(profile, now));
        if (!user.isEnabled()) {
            throw new SocialLoginException(Reason.ACCOUNT_DISABLED);
        }
        events.publishEvent(new UserLoggedInEvent(UUID.randomUUID(), user.getId(), now));
        return AuthenticatedUser.of(user.getId(), user.getEmail(), user.getPasswordHash(), user.isEnabled(),
                user.getRole().name());
    }

    private User register(SocialProfile profile, Instant now) {
        if (profile.email() == null || profile.email().isBlank()) {
            throw new SocialLoginException(Reason.EMAIL_UNAVAILABLE);
        }
        if (!profile.emailVerified()) {
            throw new SocialLoginException(Reason.EMAIL_UNVERIFIED);
        }
        String email = profile.email().trim().toLowerCase(Locale.ROOT);
        if (email.length() > 254 || users.existsByEmail(email)) {
            throw new SocialLoginException(Reason.EMAIL_IN_USE);
        }
        String username = availableUsername(profile.name(), email);
        // BCrypt rejects inputs over 72 bytes, so keep the random secret at 64 hex characters.
        String unusablePassword = encoder.encode(UUID.randomUUID().toString().replace("-", "")
                + UUID.randomUUID().toString().replace("-", ""));
        User user = users.saveAndFlush(new User(email, username, unusablePassword, now));
        PlayerProfile player = profiles.save(new PlayerProfile(user, now));
        identities.save(new ExternalIdentity(user.getId(), profile.provider(), profile.subject(), now));
        events.publishEvent(new UserRegisteredEvent(UUID.randomUUID(), user.getId(), player.getId(), now));
        return user;
    }

    private String availableUsername(String name, String email) {
        String base = sanitise(name);
        if (base.length() < 3) {
            base = sanitise(email.substring(0, email.indexOf('@')));
        }
        if (base.length() < 3) {
            base = "player";
        }
        if (!users.existsByUsername(base)) {
            return base;
        }
        for (int attempt = 0; attempt < 20; attempt++) {
            String candidate = base + "_" + (1000 + RANDOM.nextInt(9000));
            if (!users.existsByUsername(candidate)) {
                return candidate;
            }
        }
        return ("player_" + UUID.randomUUID().toString().replace("-", "")).substring(0, MAX_USERNAME);
    }

    /** Usernames are {@code [a-z0-9_]{3,32}}, matching what password registration accepts. */
    static String sanitise(String raw) {
        if (raw == null)
            return "";
        String cleaned = raw.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_")
                .replaceAll("^_+|_+$", "");
        return cleaned.length() > BASE_USERNAME ? cleaned.substring(0, BASE_USERNAME) : cleaned;
    }
}
