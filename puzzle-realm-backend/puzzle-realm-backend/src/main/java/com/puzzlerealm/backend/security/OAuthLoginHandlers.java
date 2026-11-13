package com.puzzlerealm.backend.security;

import com.puzzlerealm.backend.auth.dto.SocialProfile;
import com.puzzlerealm.backend.auth.service.SocialLoginException;
import com.puzzlerealm.backend.auth.service.SocialLoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Finishes an OpenID Connect sign-in. Spring has already validated state, the ID token signature, issuer
 * (where known), audience and expiry; this turns the provider's identity into the same server-side session
 * that password login produces (an {@link AuthenticatedUser} principal, rotated session id, CSRF cookie
 * untouched), then sends the browser back to the SPA. Failures redirect with a fixed error code only, so
 * provider messages and account details never reach the URL.
 */
@Component
public class OAuthLoginHandlers {
    private static final Logger log = LoggerFactory.getLogger(OAuthLoginHandlers.class);

    private final SocialLoginService social;
    private final SessionAuthenticationStrategy sessions;
    private final String frontendOrigin;
    private final SecurityContextRepository contexts = new HttpSessionSecurityContextRepository();

    public OAuthLoginHandlers(SocialLoginService social, SessionAuthenticationStrategy sessions,
            @org.springframework.beans.factory.annotation.Value("${app.cors.allowed-origin:http://localhost:5173}") String frontendOrigin) {
        this.social = social;
        this.sessions = sessions;
        this.frontendOrigin = frontendOrigin;
    }

    public AuthenticationSuccessHandler success() {
        return (request, response, authentication) -> {
            try {
                complete(request, response, authentication);
            } catch (SocialLoginException refused) {
                redirectToLogin(response, refused.reason().code());
            } catch (RuntimeException unexpected) {
                // Never leave the player on a server error page; the cause goes to the log, not the URL.
                log.error("Social sign-in failed after the provider accepted the login", unexpected);
                SecurityContextHolder.clearContext();
                redirectToLogin(response, "failed");
            }
        };
    }

    public AuthenticationFailureHandler failure() {
        return (request, response, exception) -> redirectToLogin(response, errorCode(exception));
    }

    private void complete(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication)
            throws IOException {
        if (!(authentication instanceof OAuth2AuthenticationToken token)
                || !(token.getPrincipal() instanceof OidcUser oidc)) {
            log.warn("Social sign-in finished without an OIDC principal");
            redirectToLogin(response, "failed");
            return;
        }
        AuthenticatedUser principal = social.signIn(profile(token.getAuthorizedClientRegistrationId(), oidc));

        Authentication session = UsernamePasswordAuthenticationToken.authenticated(principal, null,
                principal.getAuthorities());
        sessions.onAuthentication(session, request, response);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(session);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        response.sendRedirect(frontendOrigin + "/dashboard");
    }

    private static SocialProfile profile(String provider, OidcUser oidc) {
        OidcUserInfo info = oidc.getUserInfo();
        String email = firstNonNull(oidc.getEmail(), info == null ? null : info.getEmail());
        String name = firstNonNull(oidc.getFullName(), info == null ? null : info.getFullName());
        if (name == null)
            name = oidc.getPreferredUsername();
        // Google states verification explicitly; unverified e-mail addresses cannot create or access accounts.
        boolean verified = Boolean.TRUE.equals(oidc.getEmailVerified())
                || (info != null && Boolean.TRUE.equals(info.getEmailVerified()));
        return new SocialProfile(provider, oidc.getSubject(), email, verified, name);
    }

    private static String firstNonNull(String a, String b) {
        return a != null ? a : b;
    }

    private static String errorCode(AuthenticationException exception) {
        // The user pressing "Cancel" at the provider is normal, anything else is a failed or tampered flow.
        if (exception instanceof OAuth2AuthenticationException oauth
                && "access_denied".equals(oauth.getError().getErrorCode())) {
            return "cancelled";
        }
        log.warn("Social sign-in rejected: {}", exception.getClass().getSimpleName());
        return "failed";
    }

    private void redirectToLogin(HttpServletResponse response, String code) throws IOException {
        String target = UriComponentsBuilder.fromUriString(frontendOrigin).path("/login")
                .queryParam("social_error", code).build().toUriString();
        response.sendRedirect(target);
    }
}
