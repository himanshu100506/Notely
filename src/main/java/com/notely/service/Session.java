package com.notely.service;

import com.notely.model.User;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public final class Session {
    private static final Session INSTANCE = new Session();
    private static final Duration PRIVATE_UNLOCK_DURATION = Duration.ofMinutes(10);

    private Long userId;
    private String username;
    private Instant privateUnlockedUntil;
    private Clock clock = Clock.systemUTC();

    private Session() { }

    public static Session getInstance() { return INSTANCE; }

    public synchronized void login(User user) {
        userId = user.id();
        username = user.username();
        privateUnlockedUntil = null;
    }

    public synchronized long requireUserId() {
        if (userId == null) throw new IllegalStateException("No user is logged in");
        return userId;
    }

    public synchronized long getUserId() { return requireUserId(); }
    public synchronized String getUsername() { return username; }
    public synchronized boolean isLoggedIn() { return userId != null; }

    public synchronized void unlockPrivatePages() {
        requireUserId();
        privateUnlockedUntil = clock.instant().plus(PRIVATE_UNLOCK_DURATION);
    }

    public synchronized boolean isPrivateUnlocked() {
        return userId != null && privateUnlockedUntil != null && clock.instant().isBefore(privateUnlockedUntil);
    }

    public synchronized Instant getPrivateUnlockedUntil() { return privateUnlockedUntil; }

    /** Replaces the clock for deterministic unlock-expiry tests. */
    public synchronized void setClockForTesting(Clock testClock) {
        clock = Objects.requireNonNull(testClock);
    }

    public synchronized void resetClock() { clock = Clock.systemUTC(); }

    public synchronized void logout() {
        userId = null;
        username = null;
        privateUnlockedUntil = null;
    }
}
