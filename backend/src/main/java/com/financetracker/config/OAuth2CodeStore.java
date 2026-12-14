package com.financetracker.config;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Short-lived, single-use codes for Google login. In memory: one backend instance only. */
@Component
public class OAuth2CodeStore {

    private static final long LIFETIME_SECONDS = 60;

    private record Entry(String email, Instant expiresAt) {}

    private final Map<String, Entry> codes = new ConcurrentHashMap<>();

    public String create(String email) {
        codes.values().removeIf(entry -> Instant.now().isAfter(entry.expiresAt()));
        String code = UUID.randomUUID().toString();
        codes.put(code, new Entry(email, Instant.now().plusSeconds(LIFETIME_SECONDS)));
        return code;
    }

    /** Returns the email once, then forgets the code. */
    public Optional<String> consume(String code) {
        return Optional.ofNullable(codes.remove(code))
                .filter(entry -> Instant.now().isBefore(entry.expiresAt()))
                .map(Entry::email);
    }
}
