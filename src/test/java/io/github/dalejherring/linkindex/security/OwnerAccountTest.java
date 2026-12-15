package io.github.dalejherring.linkindex.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** How the owner's password reaches the app: plain, as a BCrypt hash, or made up for one run. */
class OwnerAccountTest {

    private final SecurityConfig config = new SecurityConfig();
    private final PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

    private UserDetails owner(String password, String hash, boolean required) {
        return config.ownerAccount(new OwnerProperties("owner", password, hash, required), encoder)
                .loadUserByUsername("owner");
    }

    @Test
    void aBcryptHashWorksWithOrWithoutItsPrefix() {
        String raw = new BCryptPasswordEncoder().encode("correct horse battery");
        assertThat(encoder.matches("correct horse battery", owner(null, raw, true).getPassword())).isTrue();
        assertThat(encoder.matches("correct horse battery", owner(null, "{bcrypt}" + raw, true).getPassword())).isTrue();
    }

    @Test
    void aPlainPasswordIsHashedInMemory() {
        UserDetails u = owner("local-dev-password", null, false);
        assertThat(u.getPassword()).startsWith("{bcrypt}");
        assertThat(encoder.matches("local-dev-password", u.getPassword())).isTrue();
        assertThat(u.getAuthorities()).extracting("authority").containsExactly("ROLE_OWNER");
    }

    @Test
    void productionRefusesToStartWithoutAPassword() {
        assertThatThrownBy(() -> owner(null, " ", true))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("--hash-password");
    }

    @Test
    void theHashCommandPrintsAHashThatSignsIn() {
        char[] pw = "a long owner password".toCharArray();
        String line = PasswordHashTool.hashOrProblem(pw.clone(), pw.clone());
        assertThat(line).startsWith("LINKINDEX_OWNER_PASSWORD_HASH={bcrypt}$2");
        String hash = line.substring("LINKINDEX_OWNER_PASSWORD_HASH=".length());
        assertThat(encoder.matches("a long owner password", hash)).isTrue();
    }

    @Test
    void theHashCommandChecksThePassword() {
        assertThat(PasswordHashTool.hashOrProblem("one long password".toCharArray(), "two long password".toCharArray()))
                .contains("don't match");
        assertThat(PasswordHashTool.hashOrProblem("short".toCharArray(), "short".toCharArray()))
                .contains("at least 12");
    }
}
