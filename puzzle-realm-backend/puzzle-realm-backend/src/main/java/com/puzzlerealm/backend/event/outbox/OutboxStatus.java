package com.puzzlerealm.backend.event.outbox;

public enum OutboxStatus {
    PENDING, PROCESSING, COMPLETED, FAILED
}
