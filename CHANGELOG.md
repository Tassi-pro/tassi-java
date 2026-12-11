# Changelog

## 0.1.0

First release.

- `TassiClient` built with `TassiClient.builder(apiKey).environment(Environment.SANDBOX)`.
- Resources: `rates()`, `shipments()`, `labels()`, `tracking()`, `pickupPoints()`, `webhookEndpoints()`, `wallet()`.
- Timeouts, retries with backoff and `Retry-After`; writes are retried only with an idempotency key.
- One exception class per API status, named like the PHP library.
- `Webhook.constructEvent()` verifies the `Tassi-Signature` header.
