package com.puzzlerealm.backend.common.exception;

/** An uploaded profile picture was rejected. The message is safe to show to the player (it never echoes input). */
public class InvalidAvatarException extends RuntimeException {
    public InvalidAvatarException(String message) {
        super(message);
    }
}
