package dev.infrai.fintech.config;

import java.net.URI;
import java.time.Duration;
import java.util.Map;

public record InfraiConfig(URI baseUrl, String apiKey, Duration timeout) {
    public static InfraiConfig fromEnvironment() {
        return from(System.getenv());
    }

    static InfraiConfig from(Map<String, String> environment) {
        String key = require(environment, "INFRAI_API_KEY");
        String url = environment.getOrDefault("INFRAI_BASE_URL", "https://api.infrai.cc");
        return new InfraiConfig(URI.create(url), key, Duration.ofSeconds(20));
    }

    private static String require(Map<String, String> environment, String name) {
        String value = environment.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value;
    }
}
