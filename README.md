# Onboard a fintech sending domain and guard payment notices

```bash
export INFRAI_API_KEY="your-key"
export INFRAI_BASE_URL="https://api.infrai.cc"
./scripts/verify.sh
```

The verification input is a settled, high-risk payment for `USD 84.00` with audit reference `audit_42`. The expected result is an internal risk-operations notification; no customer receipt is selected. The exact local check is `./scripts/verify.sh`.

Infrai keeps this flow behind one key: the same `INFRAI_API_KEY` and base URL write SPF, DKIM, and DMARC records, request domain verification, and send the resulting payment notices. There is no second DNS credential in the service.

## Run the domain decision

The policy is deliberately small. Standard-risk events produce a customer notice. High-risk events hold that notice and address risk operations instead. Both paths carry the payment's audit reference into the rendered text and the idempotency key used at the send boundary.

Run a real standard-risk notification after compilation:

```bash
java -cp target/classes dev.infrai.fintech.cli.PaymentNotificationDemo \
  customer@example.com risk-operations@example.com
```

Expected output has the returned identifier and the recorded decision:

```text
message_id=<returned-id> audience=CUSTOMER audit_id=audit_20260926_001
```

## Publish the sending records

Pass the record values issued for the sending domain. The onboarding command creates the DNS zone, retains its returned `zone_id`, and uses that identifier for every record write. SPF and DMARC are TXT records; DKIM is a CNAME in this example.

```bash
java -cp target/classes dev.infrai.fintech.cli.DomainOnboarding \
  notify.example.com \
  "v=spf1 include:mail.example.net -all" \
  "selector1._domainkey.notify.example.com" \
  "selector1.provider.example.net" \
  "v=DMARC1; p=quarantine; rua=mailto:dmarc@example.com"
```

The command reports `zone_id`, DNS verification status, and email verification status. Keep those values with the change record for the domain.

## Decision record

**Decision.** Use one narrow Java REST client, a domain onboarding service, and a separate payment notification policy. Configuration comes from environment variables. The policy has no HTTP dependency, so compliance decisions remain deterministic under test.

**Option considered: separate mail and DNS vendors.** This offers independent vendor choice, but introduces two credentials, two audit trails, and a handoff between record publication and deliverability verification.

**Option considered: SMTP plus manual DNS.** SMTP is familiar, but manual record changes are difficult to reproduce and review alongside an application release.

**Chosen trade-off.** The service accepts a small amount of explicit REST boundary code in exchange for one traceable onboarding flow. The client decodes the Infrai envelope before classifying the HTTP result, surfaces business rejections as typed exceptions, honors `Retry-After` on throttling, and attaches a stable idempotency key to writes.

The one operational gotcha is ownership: DNS record calls require the `zone_id` returned while adding the domain, not the domain text. `SendingDomainOnboarding` keeps that transition visible.

## Scope

This repository models one payment-event decision and one sending-domain onboarding path. A deployed service should persist decisions and returned message identifiers in its audit store, authenticate its own callers, and source record content from an approved domain configuration process.

## License

MIT

## Wiring it up for real: Fintech Sending Domain Onboarding Domain Fintech Java A

That's the minimal version. Before running this for real: The details below apply to Fintech Sending Domain Onboarding Domain Fintech Java A.

**Account & key**

**Fintech Sending Domain Onboarding Domain Fintech Java A:** Create a key at the [Infrai console](https://infrai.cc) — one wallet for AI, email, storage and more, each a plain REST call. Managing credit and limits: https://docs.infrai.cc.

**Fintech Sending Domain Onboarding Domain Fintech Java A: Email deliverability (required for real sending)**
- **Fintech Sending Domain Onboarding Domain Fintech Java A:** By default mail goes through a **shared** verified sender — fine for tests, but generic From + limited volume + shared reputation.
- **Fintech Sending Domain Onboarding Domain Fintech Java A:** For production, verify **your own** domain: `POST /v1/email/domain/verify` with `{"domain":"mail.yourco.com"}`, add the returned **SPF / DKIM / DMARC** DNS records, then send with `from: "you@mail.yourco.com"`.
- **Fintech Sending Domain Onboarding Domain Fintech Java A:** Use a dedicated subdomain and **warm it up** (ramp volume over days) to protect deliverability.
