package io.github.dalejherring.linkindex.web;

import org.springframework.http.HttpStatus;

import java.util.Locale;

/** An error with an HTTP status, a short code and a message written for the person using the site. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String message) {
        this(status, status.name().toLowerCase(Locale.ROOT), message);
    }

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    /** "bad_request", "not_found", "conflict", or a specific code such as "needs_confirmation". */
    public String getCode() {
        return code;
    }

    public static ApiException badRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }

    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, message);
    }

    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, message);
    }

    /** 409 that the owner can clear by sending the same request again with "confirm": true. */
    public static ApiException needsConfirmation(String message) {
        return new ApiException(HttpStatus.CONFLICT, "needs_confirmation", message);
    }
}
