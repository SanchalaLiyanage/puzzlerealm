package com.puzzlerealm.backend.admin.api;

import com.puzzlerealm.backend.admin.dto.EventPipelineResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "Administration", description = "Operational endpoints. Requires the ADMIN role; players receive 403.")
@SecurityRequirement(name = "sessionCookie")
@RequestMapping("/api/v1/admin")
public interface AdminApi {
    @Operation(summary = "Event pipeline health: outbox rows per delivery status")
    @GetMapping("/event-pipeline")
    EventPipelineResponse eventPipeline();
}
