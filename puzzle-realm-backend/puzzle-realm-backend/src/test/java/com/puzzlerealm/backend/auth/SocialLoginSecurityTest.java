package com.puzzlerealm.backend.auth;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.puzzlerealm.backend.auth.controller.AuthController;
import com.puzzlerealm.backend.auth.service.AuthService;
import com.puzzlerealm.backend.auth.service.SocialLoginService;
import com.puzzlerealm.backend.security.AbuseProtectionFilter;
import com.puzzlerealm.backend.security.OAuthClientConfig;
import com.puzzlerealm.backend.security.OAuthLoginHandlers;
import com.puzzlerealm.backend.security.SecurityConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;

/** Google sign-in wiring with fake credentials; no network call is made. */
@WebMvcTest(AuthController.class)
@Import({ SecurityConfig.class, AbuseProtectionFilter.class, OAuthClientConfig.class,
        OAuthLoginHandlers.class })
@org.springframework.test.context.TestPropertySource(properties = {
        "app.oauth.google.client-id=test-google-id", "app.oauth.google.client-secret=test-google-secret" })
class SocialLoginSecurityTest {
    @Autowired
    MockMvc mvc;
    @MockBean
    AuthService auth;
    @MockBean
    SocialLoginService social;
    @MockBean
    UserDetailsService userDetails;

    @Test
    void providersEndpointIsPublic() throws Exception {
        when(social.enabledProviders()).thenReturn(List.of("google"));
        mvc.perform(get("/api/v1/auth/providers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.providers[0]").value("google"));
    }

    @Test
    void googleFlowRedirectsToProviderWithStateAndNonce() throws Exception {
        String location = mvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("https://accounts.google.com/**"))
                .andReturn().getResponse().getRedirectedUrl();
        assertTrue(location.contains("state=") && location.contains("nonce=")
                && location.contains("scope=openid"));
        assertTrue(location.contains("code_challenge=") && location.contains("code_challenge_method=S256"));
        assertTrue(location.contains("redirect_uri=http://localhost/login/oauth2/code/google"));
    }

    @Test
    void forgedCallbackWithoutMatchingStateSignsNobodyIn() throws Exception {
        mvc.perform(get("/login/oauth2/code/google").param("code", "x").param("state", "forged"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login?social_error=failed"));
    }

    @Test
    void protectedApiStillRequiresASession() throws Exception {
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }
}
