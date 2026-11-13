package com.puzzlerealm.backend.common.exception;

/**
 * The player failed to prove they know the current password. Mapped to 400, never 401: the browser treats a 401 as an
 * expired session and would sign the player out over a typo.
 */
public class IncorrectPasswordException extends RuntimeException {
    public IncorrectPasswordException(String message) {
        super(message);
    }
}
