package io.github.dalejherring.linkindex.security;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Slows down password guessing: after 5 wrong passwords from one address within 15 minutes,
 * that address can't try again until 15 minutes after its oldest counted attempt.
 * A successful sign-in clears the address's count.
 */
@Component
public class LoginThrottle {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int MAX_TRACKED = 10_000;

    private final Clock clock;
    private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

    public LoginThrottle(Clock clock) {
        this.clock = clock;
    }

    /** How long this address must wait before trying again; Duration.ZERO when it may try now. */
    public Duration waitFor(String address) {
        Deque<Instant> recent = failures.get(address);
        if (recent == null) return Duration.ZERO;
        synchronized (recent) {
            Instant now = clock.instant();
            prune(recent, now);
            if (recent.size() < MAX_FAILURES) return Duration.ZERO;
            return Duration.between(now, recent.peekFirst().plus(WINDOW));
        }
    }

    public void failed(String address) {
        if (failures.size() > MAX_TRACKED) forgetExpired();
        Deque<Instant> recent = failures.computeIfAbsent(address, a -> new ArrayDeque<>());
        synchronized (recent) {
            Instant now = clock.instant();
            prune(recent, now);
            recent.addLast(now);
            while (recent.size() > MAX_FAILURES) recent.removeFirst();
        }
    }

    public void succeeded(String address) {
        failures.remove(address);
    }

    private static void prune(Deque<Instant> recent, Instant now) {
        while (!recent.isEmpty() && !recent.peekFirst().plus(WINDOW).isAfter(now)) recent.removeFirst();
    }

    private void forgetExpired() {
        Instant now = clock.instant();
        failures.entrySet().removeIf(e -> {
            synchronized (e.getValue()) {
                prune(e.getValue(), now);
                return e.getValue().isEmpty();
            }
        });
    }
}
