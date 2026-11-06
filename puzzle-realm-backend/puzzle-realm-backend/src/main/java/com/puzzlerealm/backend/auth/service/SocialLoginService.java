package com.puzzlerealm.backend.auth.service;

import com.puzzlerealm.backend.auth.dto.SocialProfile;
import com.puzzlerealm.backend.security.AuthenticatedUser;
import java.util.List;

public interface SocialLoginService {
    /** Registration ids of the providers configured on this deployment. */
    List<String> enabledProviders();

    /**
     * Finds the account linked to the external identity, creating account, profile and link on first use.
     *
     * @throws SocialLoginException when the sign-in must be refused
     */
    AuthenticatedUser signIn(SocialProfile profile);
}
