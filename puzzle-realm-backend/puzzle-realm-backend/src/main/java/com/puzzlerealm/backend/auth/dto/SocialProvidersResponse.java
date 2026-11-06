package com.puzzlerealm.backend.auth.dto;

import java.util.List;

/** Registration ids of the social providers that are configured on this deployment. */
public record SocialProvidersResponse(List<String> providers) { }
