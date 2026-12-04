package com.sbibank.enterprise.config;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
public class LoginThrottle {

    private record Window(long started, int count) {}

    private static final long MINUTE = TimeUnit.MINUTES.toNanos(1);
    private final Map<String, Window> attempts = new HashMap<>();
    private long nextCleanup = System.nanoTime();

    public synchronized void check(String username, String address) {
        long now = System.nanoTime();
        if (now >= nextCleanup) {
            attempts.values().removeIf(window -> now - window.started() >= MINUTE);
            nextCleanup = now + MINUTE;
        }
        count("ip:" + address, 120, now);
        count("user:" + username.toLowerCase(Locale.ROOT), 12, now);
    }

    private void count(String key, int limit, long now) {
        Window window = attempts.get(key);
        if (window == null || now - window.started() >= MINUTE) {
            if (window == null && attempts.size() >= 10_000) {
                reject();
            }
            attempts.put(key, new Window(now, 1));
            return;
        }
        if (window.count() >= limit) {
            reject();
        }
        attempts.put(key, new Window(window.started(), window.count() + 1));
    }

    private void reject() {
        throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many sign-in attempts. Try again shortly.");
    }
}
