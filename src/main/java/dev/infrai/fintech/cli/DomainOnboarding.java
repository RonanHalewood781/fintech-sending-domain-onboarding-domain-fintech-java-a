package dev.infrai.fintech.cli;

import dev.infrai.fintech.client.InfraiClient;
import dev.infrai.fintech.config.InfraiConfig;
import dev.infrai.fintech.service.SendingDomainOnboarding;

public final class DomainOnboarding {
    private DomainOnboarding() {}

    public static void main(String[] args) {
        if (args.length != 5) {
            System.err.println("Usage: DomainOnboarding <domain> <spf-content> <dkim-name> <dkim-content> <dmarc-content>");
            System.exit(2);
        }
        SendingDomainOnboarding workflow = new SendingDomainOnboarding(new InfraiClient(InfraiConfig.fromEnvironment()));
        SendingDomainOnboarding.Result result = workflow.onboard(
                new SendingDomainOnboarding.Request(args[0], args[1], args[2], args[3], args[4]));
        System.out.printf("zone_id=%s dns_status=%s email_status=%s%n",
                result.zoneId(), result.dnsStatus(), result.emailStatus());
    }
}
