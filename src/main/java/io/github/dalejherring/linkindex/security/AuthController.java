package io.github.dalejherring.linkindex.security;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET /api/auth/me tells the front-end whether the owner is signed in.
 * Signing in and out are POST /api/auth/login and POST /api/auth/logout, handled by Spring Security
 * (see SecurityConfig).
 */
@RestController
public class AuthController {

    /** {"owner": true, "username": "owner"} when signed in, {"owner": false, "username": null} otherwise. */
    public record Me(boolean owner, String username) {

        static Me of(Authentication auth) {
            return Owner.is(auth) ? new Me(true, auth.getName()) : new Me(false, null);
        }
    }

    @GetMapping("/api/auth/me")
    public Me me(Authentication auth) {
        return Me.of(auth);
    }
}
