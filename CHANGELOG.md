# Changelog

## Unreleased

### Added
- `PackageStatus`: `on_hold`, `customs_hold` and `returning`.

## 0.1.0

First release.

- `TassiClient` built with `TassiClient.builder(apiKey).environment(Environment.SANDBOX)`.
- Resources: `rates()`, `shipments()`, `labels()`, `tracking()`, `pickupPoints()`, `webhookEndpoints()`, `wallet()`.
- Timeouts, retries with backoff and `Retry-After`; POST writes are retried only with an idempotency key.
- `request()` for endpoints the library does not cover yet.
- `Amount` (decimal-string amounts), `IdempotencyKey` (random, `forOrder`, `check`) and constants (`Environment`, `Currency`, `OptionType`, `PackageStatus`, `LabelStatus`, `WalletMovementType`, `WebhookEndpointStatus`).
- Exceptions: `TassiException`, `ApiException` (`InvalidRequestException`, `AuthenticationException`, `PermissionException`, `NotFoundException`, `ConflictException`, `IdempotencyException`, `UnprocessableEntityException`, `RateLimitException`, `ServerException`), `NetworkException`, `InvalidParametersException`, `SignatureVerificationException`.
- `Webhook.constructEvent()`, `Webhook.verify()`, `Webhook.sign()` and `Webhook.signatureHeader()`; several secrets accepted during a rotation.
