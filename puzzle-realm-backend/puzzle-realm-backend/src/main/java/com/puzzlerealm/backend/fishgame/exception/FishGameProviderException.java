package com.puzzlerealm.backend.fishgame.exception;

public class FishGameProviderException extends RuntimeException {
    public enum Category {
        UNAVAILABLE, TIMEOUT, INVALID_RESPONSE, CIRCUIT_OPEN
    }

    private final Category category;

    public FishGameProviderException(String message) {
        this(Category.UNAVAILABLE, message, null);
    }

    public FishGameProviderException(String message, Throwable cause) {
        this(Category.UNAVAILABLE, message, cause);
    }

    public FishGameProviderException(Category category, String message) {
        this(category, message, null);
    }

    public FishGameProviderException(Category category, String message, Throwable cause) {
        super(message, cause);
        this.category = category;
    }

    public Category category() {
        return category;
    }
}
