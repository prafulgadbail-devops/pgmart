package com.pgmart.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class RateLimiterTest {

    private final AtomicLong clock = new AtomicLong(1_000);
    private final RateLimiter limiter = new RateLimiter(3, 2, clock::get);

    @Test
    void aClientIsStoppedAfterTheLimitAndAllowedAgainNextMinute() {
        assertThat(limiter.allow("1.1.1.1", "/api/books")).isTrue();
        assertThat(limiter.allow("1.1.1.1", "/api/books")).isTrue();
        assertThat(limiter.allow("1.1.1.1", "/api/books")).isTrue();
        assertThat(limiter.allow("1.1.1.1", "/api/books")).isFalse();
        assertThat(limiter.allow("2.2.2.2", "/api/books")).isTrue();

        clock.addAndGet(60_000);
        assertThat(limiter.allow("1.1.1.1", "/api/books")).isTrue();
    }

    @Test
    void loginPathsHaveTheirOwnLowerLimit() {
        assertThat(limiter.allow("1.1.1.1", "/api/auth/login")).isTrue();
        assertThat(limiter.allow("1.1.1.1", "/api/auth/login")).isTrue();
        assertThat(limiter.allow("1.1.1.1", "/api/auth/login")).isFalse();
        assertThat(limiter.allow("1.1.1.1", "/api/books")).isTrue();
    }
}
