package io.github.dalejherring.linkindex.web;

import io.github.dalejherring.linkindex.link.VideoUrl;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Locale;

/** Turns exceptions into {"error", "message"} JSON so the front-end can show the message as is. */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> api(ApiException e) {
        return ResponseEntity.status(e.getStatus()).body(new ApiError(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(VideoUrl.InvalidVideoUrlException.class)
    ResponseEntity<ApiError> badUrl(VideoUrl.InvalidVideoUrlException e) {
        return body(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> invalid(MethodArgumentNotValidException e) {
        FieldError first = e.getBindingResult().getFieldError();
        String message = first != null && first.getDefaultMessage() != null
                ? first.getDefaultMessage()
                : "Check the form and try again.";
        return body(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException e) {
        return body(HttpStatus.BAD_REQUEST, "The request body is not valid JSON for this endpoint.");
    }

    /** Two saves of the same video at the same moment: the unique key catches the second one. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> conflict(DataIntegrityViolationException e) {
        return body(HttpStatus.CONFLICT, "This video is already on the index.");
    }

    private static ResponseEntity<ApiError> body(HttpStatus status, String message) {
        String code = status.name().toLowerCase(Locale.ROOT);
        return ResponseEntity.status(status).body(new ApiError(code, message));
    }
}
