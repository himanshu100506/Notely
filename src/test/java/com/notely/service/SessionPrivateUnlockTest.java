package com.notely.service;

import com.notely.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class SessionPrivateUnlockTest {
    private final Session session = Session.getInstance();

    @AfterEach
    void resetSession() {
        session.logout();
        session.resetClock();
    }

    @Test
    void privateUnlockExpiresTenMinutesAfterUnlockAndLogoutClearsIt() {
        Instant start = Instant.parse("2026-01-01T00:00:00Z");
        AtomicReference<Instant> now = new AtomicReference<>(start);
        session.setClockForTesting(new MutableClock(now));
        session.login(new User(43, "tester", "tester@example.invalid", "hash"));

        assertFalse(session.isPrivateUnlocked());
        session.unlockPrivatePages();
        assertTrue(session.isPrivateUnlocked());
        assertEquals(start.plusSeconds(600), session.getPrivateUnlockedUntil());

        now.set(start.plusSeconds(599));
        assertTrue(session.isPrivateUnlocked());
        now.set(start.plusSeconds(600));
        assertFalse(session.isPrivateUnlocked());

        session.unlockPrivatePages();
        session.logout();
        assertFalse(session.isPrivateUnlocked());
        assertNull(session.getPrivateUnlockedUntil());
    }

    private static final class MutableClock extends Clock {
        private final AtomicReference<Instant> now;
        private MutableClock(AtomicReference<Instant> now) { this.now = now; }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now.get(); }
    }
}
