package dev.infrai.fintech.client;

import java.util.Map;

public final class InfraiException extends RuntimeException {
    private final String code;
    private final int status;
    private final Map<String, Object> detail;

    public InfraiException(String code, int status, Map<String, Object> detail) {
        super(code + " (HTTP " + status + ")");
        this.code = code;
        this.status = status;
        this.detail = Map.copyOf(detail);
    }

    public String code() { return code; }
    public int status() { return status; }
    public Map<String, Object> detail() { return detail; }
    public boolean isClientRejection() { return status >= 400 && status < 500 && status != 429; }
}
