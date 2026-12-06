package dev.infrai.fintech.service;

import dev.infrai.fintech.client.InfraiClient;
import dev.infrai.fintech.domain.NotificationDecision;
import dev.infrai.fintech.domain.PaymentEvent;

public final class PaymentNotificationService {
    private final PaymentNotificationPolicy policy;
    private final InfraiClient client;

    public PaymentNotificationService(PaymentNotificationPolicy policy, InfraiClient client) {
        this.policy = policy;
        this.client = client;
    }

    public Delivery notify(PaymentEvent event) {
        NotificationDecision decision = policy.decide(event);
        String messageId = client.sendEmail(decision.recipient(), decision.subject(), decision.text(), decision.auditId());
        return new Delivery(messageId, decision.audience(), decision.auditId());
    }

    public record Delivery(String messageId, NotificationDecision.Audience audience, String auditId) {}
}
