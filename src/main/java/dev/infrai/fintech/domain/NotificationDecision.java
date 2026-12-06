package dev.infrai.fintech.domain;

public record NotificationDecision(Audience audience, String recipient, String subject, String text, String auditId) {
    public enum Audience { CUSTOMER, RISK_OPERATIONS }
}
