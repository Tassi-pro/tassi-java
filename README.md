# Tassi for Java

Official Java library for the [Tassi](https://tassi.pro) logistics API. Server-side only: it uses your secret key.

```xml
<dependency>
  <groupId>pro.tassi</groupId>
  <artifactId>tassi-java</artifactId>
  <version>0.1.0</version>
</dependency>
```

```groovy
implementation 'pro.tassi:tassi-java:0.1.0'
```

Java 11 or later. The only dependency is Jackson.

## Quick start

```java
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.List;
import pro.tassi.*;
import pro.tassi.service.Shipments;

TassiClient tassi =
    TassiClient.builder(System.getenv("TASSI_SECRET_KEY")) // tassi_sec_...
        .environment(Environment.SANDBOX) // or PRODUCTION
        .timeout(Duration.ofSeconds(10)) // default
        .maxRetries(2) // default
        .build();

JsonNode rates = tassi.rates().get(params); // params: Map<String, Object>, API field names

JsonNode created = tassi.shipments().create(shipment,
    RequestOptions.builder().idempotencyKey(IdempotencyKey.forOrder("1001", "create")).build());
JsonNode option = Shipments.findOption(created, OptionType.STANDARD);
tassi.shipments().confirm(option.get("route").get("id").asLong(),
    RequestOptions.builder().idempotencyKey(IdempotencyKey.forOrder("1001", "confirm")).build());
```

Charge your customer the rate's `total_price`, never the delivery option's `cost` (it excludes the Tassi commission). Amounts are decimal strings like `"16.23"`: compare or add them with `Amount.toCents` / `Amount.equals` or `BigDecimal`, never `double`. Wallet numbers already come back as strings.

Resources: `rates()`, `shipments()`, `labels()`, `tracking()`, `pickupPoints()`, `webhookEndpoints()`, `wallet()`. Responses are Jackson `JsonNode`s. Optional values go in a last `RequestOptions` argument (`idempotencyKey`, `reason`, `page`, `perPage`...). For an endpoint not covered yet: `tassi.request(method, path, options)`.

## Errors

Every exception is unchecked and extends `TassiException`:

| Exception                    | When                                                                                     |
| ---------------------------- | ---------------------------------------------------------------------------------------- |
| `InvalidParametersException` | Rejected before the call. `getProblems()` lists every problem.                           |
| `ApiException`               | The API answered with an error: `NotFoundException`, `UnprocessableEntityException`, `ConflictException`... See `getStatusCode()` and `isTemporary()`. |
| `NetworkException`           | No answer after the retries. Retry later with the same idempotency key.                  |

Network errors, 429 and 5xx are retried with backoff (honoring `Retry-After`). Every create, confirm, cancel, `rollSecret`, pickup point create and webhook endpoint create sends an idempotency key, generated if you give none, so it is retried safely. PUT, PATCH, DELETE and rates are retried without a key.

## Webhooks

```java
JsonNode event = Webhook.constructEvent(rawBody, request.getHeader("Tassi-Signature"), webhookSecret);
```

Pass the raw body, before any JSON parsing. A bad or old signature throws `SignatureVerificationException`. After `webhookEndpoints().rollSecret(id)`, accept both secrets until the switch is done: `Webhook.constructEvent(rawBody, header, List.of(oldSecret, newSecret))`.

## Documentation

API reference and guides: [docs.tassi.pro](https://docs.tassi.pro).

## License

MIT
