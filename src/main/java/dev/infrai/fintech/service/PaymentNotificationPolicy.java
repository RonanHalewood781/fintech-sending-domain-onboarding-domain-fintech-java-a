package dev.infrai.fintech.service;

import dev.infrai.fintech.domain.NotificationDecision;
import dev.infrai.fintech.domain.PaymentEvent;

import java.util.Locale;

public final class PaymentNotificationPolicy {
    private final String riskOperationsEmail;

    public PaymentNotificationPolicy(String riskOperationsEmail) {
        this.riskOperationsEmail = riskOperationsEmail;
    }

    public NotificationDecision decide(PaymentEvent event) {
        if (event.risk() == PaymentEvent.Risk.HIGH) {
            return new NotificationDecision(NotificationDecision.Audience.RISK_OPERATIONS, riskOperationsEmail,
                    "Payment review: " + event.paymentId(),
                    "Review payment " + event.paymentId() + ". Customer notification is held. Audit reference: " + event.auditId(),
                    event.auditId());
        }
        String amount = String.format(Locale.ROOT, "%s %.2f", event.currency(), event.amountMinor() / 100.0);
        String outcome = event.state() == PaymentEvent.State.SETTLED ? "settled" : "declined";
        return new NotificationDecision(NotificationDecision.Audience.CUSTOMER, event.customerEmail(),
                "Payment " + outcome + ": " + event.paymentId(),
                "Your payment " + event.paymentId() + " for " + amount + " was " + outcome
                        + ". Audit reference: " + event.auditId(), event.auditId());
    }
}
