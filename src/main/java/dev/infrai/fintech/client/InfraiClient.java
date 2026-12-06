package dev.infrai.fintech.client;

import dev.infrai.fintech.config.InfraiConfig;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

public final class InfraiClient {
    private static final int MAX_ATTEMPTS = 4;
    private final InfraiConfig config;
    private final HttpClient http;

    public InfraiClient(InfraiConfig config) {
        this.config = config;
        this.http = HttpClient.newBuilder().connectTimeout(config.timeout()).build();
    }

    public String addDomain(String domain) {
        Map<String, Object> data = request("POST", "/v1/dns/domain/add", Map.of("domain", domain), true);
        return requiredString(data, "zone_id");
    }

    public void upsertRecord(String zoneId, String type, String name, String content) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("zone_id", zoneId);
        body.put("record_type", type);
        body.put("name", name);
        body.put("content", content);
        body.put("ttl", 300);
        request("PUT", "/v1/dns/record/upsert", body, true);
    }

    public String verifyDnsDomain(String domain) {
        Map<String, Object> data = request("POST", "/v1/dns/domain/verify", Map.of("domain", domain), true);
        return optionalString(data, "status", "submitted");
    }

    public String verifyEmailDomain(String domain) {
        Map<String, Object> data = request("POST", "/v1/email/domain/verify", Map.of("domain", domain), true);
        Object verification = data.get("verification");
        if (verification instanceof Map<?, ?> map) {
            Object status = map.get("status");
            if (status instanceof String text) return text;
        }
        return "submitted";
    }

    // Canonical capability marker: infrai.email.send
    public String sendEmail(String to, String subject, String text, String auditId) {
        Map<String, Object> body = Map.of("to", to, "subject", subject, "body", text);
        Map<String, Object> data = request("POST", "/v1/email/send", body, true, auditId);
        return requiredString(data, "message_id");
    }

    private Map<String, Object> request(String method, String path, Map<String, Object> body, boolean write) {
        return request(method, path, body, write, null);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> request(String method, String path, Map<String, Object> body,
                                        boolean write, String idempotencySeed) {
        String payload = Json.stringify(body);
        String idempotencyKey = write ? stableKey(idempotencySeed == null ? method + path + payload : idempotencySeed) : null;
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(resolve(path))
                    .timeout(config.timeout())
                    .header("Authorization", "Bearer " + config.apiKey())
                    .header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(payload));
            if (idempotencyKey != null) builder.header("Idempotency-Key", idempotencyKey);
            HttpResponse<String> response;
            try {
                response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            } catch (IOException error) {
                if (attempt + 1 == MAX_ATTEMPTS) throw new IllegalStateException("Infrai transport failed", error);
                sleep(Duration.ofMillis(250L << attempt));
                continue;
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Infrai request interrupted", error);
            }

            Object decoded;
            try { decoded = Json.parse(response.body()); }
            catch (IllegalArgumentException error) {
                throw new IllegalStateException("Infrai returned a non-JSON response", error);
            }
            if (!(decoded instanceof Map<?, ?> rawEnvelope)) throw new IllegalStateException("Infrai envelope is not an object");
            Map<String, Object> envelope = (Map<String, Object>) rawEnvelope;
            if (Boolean.FALSE.equals(envelope.get("ok"))) {
                Map<String, Object> detail = envelope.get("error") instanceof Map<?, ?> raw
                        ? (Map<String, Object>) raw : Map.of();
                String code = optionalString(detail, "code", "REQUEST_REJECTED");
                if (response.statusCode() == 429 && attempt + 1 < MAX_ATTEMPTS) {
                    sleep(retryDelay(response, attempt));
                    continue;
                }
                throw new InfraiException(code, response.statusCode(), detail);
            }
            if (!Boolean.TRUE.equals(envelope.get("ok"))) throw new IllegalStateException("Infrai envelope has no ok result");
            if (response.statusCode() >= 500) throw new IllegalStateException("Infrai service response: HTTP " + response.statusCode());
            Object data = envelope.get("data");
            return data instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
        }
        throw new IllegalStateException("Retry budget exhausted");
    }

    private URI resolve(String path) { return config.baseUrl().resolve(path); }

    private static Duration retryDelay(HttpResponse<?> response, int attempt) {
        String value = response.headers().firstValue("Retry-After").orElse("");
        try { return Duration.ofSeconds(Math.max(1, Long.parseLong(value))); }
        catch (NumberFormatException ignored) { return Duration.ofMillis(500L << attempt); }
    }

    private static void sleep(Duration duration) {
        try { Thread.sleep(duration.toMillis()); }
        catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Retry interrupted", error);
        }
    }

    private static String stableKey(String seed) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(seed.getBytes(StandardCharsets.UTF_8));
            return "fintech-" + HexFormat.of().formatHex(digest, 0, 16);
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }

    private static String requiredString(Map<String, Object> data, String field) {
        Object value = data.get(field);
        if (value instanceof String text && !text.isBlank()) return text;
        throw new IllegalStateException("Infrai data is missing " + field);
    }

    private static String optionalString(Map<String, Object> data, String field, String fallback) {
        Object value = data.get(field);
        return value instanceof String text && !text.isBlank() ? text : fallback;
    }
}
