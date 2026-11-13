package com.puzzlerealm.backend.admin;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.puzzlerealm.backend.admin.controller.AdminController;
import com.puzzlerealm.backend.event.outbox.DomainEventOutboxService;
import com.puzzlerealm.backend.security.AbuseProtectionFilter;
import com.puzzlerealm.backend.security.SecurityConfig;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;

/** Role-based authorisation: the real {@link SecurityConfig} rules are loaded, only collaborators are mocked. */
@WebMvcTest(AdminController.class)
@Import({ SecurityConfig.class, AbuseProtectionFilter.class })
class AdminSecurityTest {
    @Autowired
    MockMvc mvc;
    @MockBean
    DomainEventOutboxService outbox;
    @MockBean
    UserDetailsService userDetails;

    @Test
    void anonymousUserIsUnauthorised() throws Exception {
        mvc.perform(get("/api/v1/admin/event-pipeline")).andExpect(status().isUnauthorized());
    }

    @Test
    void playerRoleIsForbidden() throws Exception {
        mvc.perform(get("/api/v1/admin/event-pipeline").with(user("player").roles("PLAYER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminRoleSeesOutboxCounts() throws Exception {
        when(outbox.countByStatus()).thenReturn(Map.of("PENDING", 2L, "COMPLETED", 5L));

        mvc.perform(get("/api/v1/admin/event-pipeline").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(7))
                .andExpect(jsonPath("$.outboxByStatus.COMPLETED").value(5));
    }
}
