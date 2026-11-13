package com.puzzlerealm.backend.admin.dto;

import java.util.Map;

/** Operational view of the transactional outbox: how many events sit in each delivery state. */
public record EventPipelineResponse(Map<String, Long> outboxByStatus, long total) {
}
