package io.github.dalejherring.linkindex.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Owner sign-in settings, read from application.properties or environment variables:
 * <ul>
 *   <li>LINKINDEX_OWNER_USERNAME (default "owner")</li>
 *   <li>LINKINDEX_OWNER_PASSWORD_HASH: a BCrypt hash; preferred in production</li>
 *   <li>LINKINDEX_OWNER_PASSWORD: a plain password; handy on your own machine</li>
 * </ul>
 * With neither password set, the app makes up a password at startup and prints it to the log.
 */
@ConfigurationProperties("linkindex.owner")
public record OwnerProperties(
        @DefaultValue("owner") String username,
        String password,
        String passwordHash
) {
}
