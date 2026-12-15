package io.github.dalejherring.linkindex.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class LoginThrottleTest {

    /** A clock the test moves by hand. */
    static final class TestClock extends Clock {
        private Instant now = Instant.parse("2026-12-15T18:00:00Z");

        void advance(Duration d) { now = now.plus(d); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    private final TestClock clock = new TestClock();
    private final LoginThrottle throttle = new LoginThrottle(clock);

    @Test
    void fiveWrongPasswordsPauseThatAddressOnly() {
        for (int i = 0; i < 4; i++) throttle.failed("203.0.113.9");
        assertThat(throttle.waitFor("203.0.113.9")).isZero();

        throttle.failed("203.0.113.9");
        assertThat(throttle.waitFor("203.0.113.9")).isEqualTo(Duration.ofMinutes(15));
        assertThat(throttle.waitFor("198.51.100.4")).isZero();
    }

    @Test
    void thePauseEndsFifteenMinutesAfterTheOldestCountedAttempt() {
        for (int i = 0; i < 5; i++) {
            throttle.failed("203.0.113.9");
            clock.advance(Duration.ofMinutes(1));
        }
        assertThat(throttle.waitFor("203.0.113.9")).isEqualTo(Duration.ofMinutes(10));
        clock.advance(Duration.ofMinutes(10));
        assertThat(throttle.waitFor("203.0.113.9")).isZero();
    }

    @Test
    void aSuccessfulSignInClearsTheCount() {
        for (int i = 0; i < 4; i++) throttle.failed("203.0.113.9");
        throttle.succeeded("203.0.113.9");
        throttle.failed("203.0.113.9");
        assertThat(throttle.waitFor("203.0.113.9")).isZero();
    }
}
