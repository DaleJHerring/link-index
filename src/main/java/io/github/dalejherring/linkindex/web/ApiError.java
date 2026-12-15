package io.github.dalejherring.linkindex.web;

/** Every API error has this shape, e.g. {"error": "not_found", "message": "That link no longer exists."}. */
public record ApiError(String error, String message) {
}
