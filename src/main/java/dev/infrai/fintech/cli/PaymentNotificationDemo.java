package dev.infrai.fintech.cli;

import dev.infrai.fintech.client.InfraiClient;
import dev.infrai.fintech.config.InfraiConfig;
import dev.infrai.fintech.domain.PaymentEvent;
import dev.infrai.fintech.service.PaymentNotificationPolicy;
import dev.infrai.fintech.service.PaymentNotificationService;

public final class PaymentNotificationDemo {
    private PaymentNotificationDemo() {}

    public static void main(String[] args) {
        if (args.length != 2) {
            System.err.println("Usage: PaymentNotificationDemo <customer-email> <risk-operations-email>");
            System.exit(2);
        }
        PaymentEvent event = new PaymentEvent("pay_20260926_001", args[0], 12900, "USD",
                PaymentEvent.State.SETTLED, PaymentEvent.Risk.STANDARD, "audit_20260926_001");
        PaymentNotificationService service = new PaymentNotificationService(
                new PaymentNotificationPolicy(args[1]), new InfraiClient(InfraiConfig.fromEnvironment()));
        PaymentNotificationService.Delivery delivery = service.notify(event);
        System.out.printf("message_id=%s audience=%s audit_id=%s%n",
                delivery.messageId(), delivery.audience(), delivery.auditId());
    }
}
