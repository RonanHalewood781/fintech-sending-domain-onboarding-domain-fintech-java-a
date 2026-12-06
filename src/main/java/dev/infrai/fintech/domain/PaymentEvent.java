package dev.infrai.fintech.domain;

import java.util.Objects;

public record PaymentEvent(String paymentId, String customerEmail, long amountMinor,
                           String currency, State state, Risk risk, String auditId) {
    public PaymentEvent {
        Objects.requireNonNull(paymentId);
        Objects.requireNonNull(customerEmail);
        Objects.requireNonNull(currency);
        Objects.requireNonNull(state);
        Objects.requireNonNull(risk);
        Objects.requireNonNull(auditId);
        if (amountMinor <= 0) throw new IllegalArgumentException("amountMinor must be positive");
    }

    public enum State { SETTLED, DECLINED }
    public enum Risk { STANDARD, HIGH }
}
