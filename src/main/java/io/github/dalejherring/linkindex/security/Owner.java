package io.github.dalejherring.linkindex.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;

/** The one account that can change the index. */
public final class Owner {

    /** Spring Security role name; the authority is "ROLE_OWNER". */
    public static final String ROLE = "OWNER";
    private static final String AUTHORITY = "ROLE_" + ROLE;

    private Owner() {
    }

    public static boolean is(Authentication auth) {
        return auth != null
                && auth.isAuthenticated()
                && !(auth instanceof AnonymousAuthenticationToken)
                && auth.getAuthorities().stream().anyMatch(a -> AUTHORITY.equals(a.getAuthority()));
    }
}
