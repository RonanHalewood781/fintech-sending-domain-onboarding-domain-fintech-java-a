package dev.infrai.fintech.service;

import dev.infrai.fintech.client.InfraiClient;

public final class SendingDomainOnboarding {
    private final InfraiClient client;

    public SendingDomainOnboarding(InfraiClient client) { this.client = client; }

    public Result onboard(Request request) {
        String zoneId = client.addDomain(request.domain());
        client.upsertRecord(zoneId, "TXT", request.domain(), request.spfContent());
        client.upsertRecord(zoneId, "CNAME", request.dkimName(), request.dkimContent());
        client.upsertRecord(zoneId, "TXT", "_dmarc." + request.domain(), request.dmarcContent());
        String dnsStatus = client.verifyDnsDomain(request.domain());
        String emailStatus = client.verifyEmailDomain(request.domain());
        return new Result(zoneId, dnsStatus, emailStatus);
    }

    public record Request(String domain, String spfContent, String dkimName,
                          String dkimContent, String dmarcContent) {}
    public record Result(String zoneId, String dnsStatus, String emailStatus) {}
}
