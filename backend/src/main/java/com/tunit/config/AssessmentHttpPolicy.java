package com.tunit.config;

import com.tunit.common.error.*;
import java.net.URI;
import java.time.*;
import java.util.*;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** Explicit, time-bounded exception for synthetic assessment data; prod stays HTTPS-only. */
@Component
public final class AssessmentHttpPolicy {
    public static final String ORIGIN = "http://s.jedutools.io:23107";
    public static final String COOKIE = "TUNIT_ASSESSMENT_SESSION";
    private final boolean active;
    private final Instant expires;
    private final Clock clock;

    public AssessmentHttpPolicy(Environment env, Clock clock) {
        this.clock = clock;
        this.active = Arrays.asList(env.getActiveProfiles()).contains("assessment-http");
        validateConfiguration(env, clock);
        this.expires = active ? Instant.parse(env.getProperty("ASSESSMENT_HTTP_EXPIRES_AT")) : Instant.MAX;
    }
    public static void validateConfiguration(Environment env, Clock clock) {
        var profiles = Arrays.asList(env.getActiveProfiles());
        if (!profiles.contains("assessment-http")) return;
        var invalid = new LinkedHashSet<String>();
        if (profiles.contains("prod")) invalid.add("SPRING_PROFILES_ACTIVE");
        for (var entry : Map.of(
                "ASSESSMENT_HTTP_ENABLED", "true", "APP_PUBLIC_URL", ORIGIN,
                "SESSION_COOKIE_SECURE", "false", "DB_URL", "jdbc:postgresql://127.0.0.1:5432/tunit_assessment",
                "DB_USERNAME", "tunit_assessment", "server.port", "8081", "server.address", "127.0.0.1",
                "server.servlet.session.cookie.name", COOKIE).entrySet()) {
            if (!entry.getValue().equals(env.getProperty(entry.getKey()))) invalid.add(entry.getKey());
        }
        if (env.getProperty("DB_PASSWORD", "").isBlank()) invalid.add("DB_PASSWORD");
        if (!"false".equals(env.getProperty("server.servlet.session.cookie.secure"))) invalid.add("server.servlet.session.cookie.secure");
        if (!"true".equals(env.getProperty("server.servlet.session.cookie.http-only"))) invalid.add("server.servlet.session.cookie.http-only");
        if (!"lax".equalsIgnoreCase(env.getProperty("server.servlet.session.cookie.same-site"))) invalid.add("server.servlet.session.cookie.same-site");
        try {
            var expiry = Instant.parse(env.getProperty("ASSESSMENT_HTTP_EXPIRES_AT", ""));
            if (!expiry.isAfter(clock.instant()) || expiry.isAfter(clock.instant().plus(Duration.ofDays(31)))) invalid.add("ASSESSMENT_HTTP_EXPIRES_AT");
        } catch (DateTimeException ignored) { invalid.add("ASSESSMENT_HTTP_EXPIRES_AT"); }
        if (!invalid.isEmpty()) throw new IllegalStateException("TUNIT_ASSESSMENT_CONFIGURATION_INVALID: " + String.join(",", invalid));
    }
    public boolean active() { return active; }
    public boolean open() { return !active || clock.instant().isBefore(expires); }
    public boolean allowsPublicUrl(String base) {
        URI url = URI.create(base);
        boolean local = Set.of("localhost", "127.0.0.1", "[::1]").contains(Objects.toString(url.getHost(), ""));
        if (url.getHost() == null || url.getUserInfo() != null || url.getFragment() != null || url.getQuery() != null) return false;
        return "https".equalsIgnoreCase(url.getScheme()) || local && "http".equalsIgnoreCase(url.getScheme())
            || active && open() && ORIGIN.equals(base);
    }
    public boolean allowsRequest(String host, String origin) {
        return !active || open() && "s.jedutools.io:23107".equals(host) && (origin == null || ORIGIN.equals(origin));
    }
    public void requireSyntheticEmail(String email) {
        if (active && (email == null || !email.toLowerCase(Locale.ROOT).endsWith("@example.test")))
            throw new BusinessException(ErrorCode.ASSESSMENT_EMAIL_REQUIRED);
    }
}
