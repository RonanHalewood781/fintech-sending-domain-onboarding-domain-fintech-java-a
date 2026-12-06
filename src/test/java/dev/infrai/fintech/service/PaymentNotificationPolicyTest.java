package dev.infrai.fintech.service;

import dev.infrai.fintech.domain.NotificationDecision;
import dev.infrai.fintech.domain.PaymentEvent;

public final class PaymentNotificationPolicyTest {
    public static void main(String[] args) {
        PaymentNotificationPolicy policy = new PaymentNotificationPolicy("risk@example.test");
        PaymentEvent event = new PaymentEvent("pay_42", "customer@example.test", 8400, "USD",
                PaymentEvent.State.SETTLED, PaymentEvent.Risk.HIGH, "audit_42");

        NotificationDecision decision = policy.decide(event);

        check(decision.audience() == NotificationDecision.Audience.RISK_OPERATIONS, "high risk must route to review");
        check(decision.recipient().equals("risk@example.test"), "customer receipt must be held");
        check(decision.text().contains("audit_42"), "audit reference must survive rendering");
        System.out.println("PASS high-risk payment routes to risk operations with audit reference");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
