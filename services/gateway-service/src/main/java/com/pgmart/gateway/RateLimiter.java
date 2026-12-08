package com.pgmart.gateway;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Counts requests per client and minute (kept in this pod's memory). Login, sign-up and password
 * paths get a lower limit than the rest, so a password-guessing script is stopped early.
 */
@Component
public class RateLimiter {

    private static final long WINDOW_MS = 60_000;
    private static final int CLEAN_AT = 10_000;

    private record Window(long start, int count) {
    }

    private final int perMinute;
    private final int authPerMinute;
    private final LongSupplier now;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    @Autowired
    public RateLimiter(@Value("${app.rate-limit.per-minute}") int perMinute,
                       @Value("${app.rate-limit.auth-per-minute}") int authPerMinute) {
        this(perMinute, authPerMinute, System::currentTimeMillis);
    }

    RateLimiter(int perMinute, int authPerMinute, LongSupplier now) {
        this.perMinute = perMinute;
        this.authPerMinute = authPerMinute;
        this.now = now;
    }

    /** True when this request is allowed. */
    public boolean allow(String client, String path) {
        boolean auth = path.startsWith("/api/auth");
        int limit = auth ? authPerMinute : perMinute;
        long t = now.getAsLong();
        if (windows.size() > CLEAN_AT) {
            windows.entrySet().removeIf(e -> t - e.getValue().start() >= WINDOW_MS);
        }
        Window w = windows.merge((auth ? "auth:" : "api:") + client, new Window(t, 1),
                (old, fresh) -> t - old.start() >= WINDOW_MS ? fresh : new Window(old.start(), old.count() + 1));
        return w.count() <= limit;
    }
}
