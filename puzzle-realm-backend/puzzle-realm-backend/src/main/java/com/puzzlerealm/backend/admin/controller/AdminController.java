package com.puzzlerealm.backend.admin.controller;

import com.puzzlerealm.backend.admin.api.AdminApi;
import com.puzzlerealm.backend.admin.dto.EventPipelineResponse;
import com.puzzlerealm.backend.event.outbox.DomainEventOutboxService;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

/**
 * Role-protected operations. Authorisation is enforced twice (defence in depth): the URL rule in
 * {@code SecurityConfig} and {@code @PreAuthorize} on the handler.
 */
@RestController
public class AdminController implements AdminApi {
    private final DomainEventOutboxService outbox;

    public AdminController(DomainEventOutboxService outbox) {
        this.outbox = outbox;
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public EventPipelineResponse eventPipeline() {
        Map<String, Long> counts = outbox.countByStatus();
        return new EventPipelineResponse(counts, counts.values().stream().mapToLong(Long::longValue).sum());
    }
}
