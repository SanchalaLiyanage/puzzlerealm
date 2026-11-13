package com.puzzlerealm.backend.common.exception;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.security.authentication.BadCredentialsException;
import com.puzzlerealm.backend.fishgame.exception.FishGameProviderException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ResourceNotFoundException.class)
    ProblemDetail notFound(ResourceNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(InvalidGameStateException.class)
    ProblemDetail invalidState(InvalidGameStateException ex) {
        return problem(HttpStatus.CONFLICT, "INVALID_GAME_STATE", ex.getMessage());
    }

    @ExceptionHandler(IncorrectPasswordException.class)
    ProblemDetail incorrectPassword(IncorrectPasswordException ex) {
        return problem(HttpStatus.BAD_REQUEST, "INCORRECT_PASSWORD", ex.getMessage());
    }

    @ExceptionHandler({ BadCredentialsException.class })
    ProblemDetail credentials(RuntimeException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid credentials");
    }

    @ExceptionHandler({ IllegalArgumentException.class, MethodArgumentNotValidException.class })
    ProblemDetail invalid(Exception ex) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "The request is invalid");
    }

    @ExceptionHandler(InvalidAvatarException.class)
    ProblemDetail invalidAvatar(InvalidAvatarException ex) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_AVATAR", ex.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ProblemDetail avatarTooLarge(MaxUploadSizeExceededException ex) {
        return problem(HttpStatus.PAYLOAD_TOO_LARGE, "UPLOAD_TOO_LARGE",
                "The image must be 2 MB or smaller.");
    }

    @ExceptionHandler({ MissingServletRequestPartException.class, MultipartException.class })
    ProblemDetail missingUpload(Exception ex) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_AVATAR", "Choose an image to upload.");
    }

    @ExceptionHandler(FishGameProviderException.class)
    ProblemDetail providerUnavailable(FishGameProviderException ex) {
        String code = switch (ex.category()) {
        case TIMEOUT -> "FISH_GAME_PROVIDER_TIMEOUT";
        case INVALID_RESPONSE -> "FISH_GAME_PROVIDER_INVALID_RESPONSE";
        case CIRCUIT_OPEN -> "FISH_GAME_PROVIDER_CIRCUIT_OPEN";
        case UNAVAILABLE -> "FISH_GAME_PROVIDER_UNAVAILABLE";
        };
        return problem(HttpStatus.SERVICE_UNAVAILABLE, code, "Fish Rescue is temporarily unavailable");
    }

    private ProblemDetail problem(HttpStatus status, String code, String message) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
        detail.setType(URI.create("https://puzzlerealm.dev/problems/" + code.toLowerCase()));
        detail.setProperty("code", code);
        return detail;
    }
}
