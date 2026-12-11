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
import pro.tassi.*;
import pro.tassi.service.Shipments;

TassiClient tassi =
    TassiClient.builder(System.getenv("TASSI_SECRET_KEY")) // tassi_sec_...
        .environment(Environment.SANDBOX) // or PRODUCTION
        .build();

JsonNode rates = tassi.rates().get(params); // params: Map<String, Object>, API field names

JsonNode created = tassi.shipments().create(shipment,
    RequestOptions.builder().idempotencyKey(IdempotencyKey.forOrder("1001", "create")).build());
JsonNode option = Shipments.findOption(created, OptionType.STANDARD);
tassi.shipments().confirm(option.get("route").get("id").asLong(),
    RequestOptions.builder().idempotencyKey(IdempotencyKey.forOrder("1001", "confirm")).build());
```

Charge your customer the rate's `total_price`, never the delivery option's `cost` (it excludes the Tassi commission).

Resources: `rates()`, `shipments()`, `labels()`, `tracking()`, `pickupPoints()`, `webhookEndpoints()`, `wallet()`. Responses are Jackson `JsonNode`s. Optional values go in a last `RequestOptions` argument (`idempotencyKey`, `reason`, `page`, `perPage`...). For an endpoint not covered yet: `tassi.request(method, path, options)`.

## Errors

Every exception is unchecked and extends `TassiException`:

| Exception                    | When                                                                                     |
| ---------------------------- | ---------------------------------------------------------------------------------------- |
| `InvalidParametersException` | Rejected before the call. `getProblems()` lists every problem.                           |
| `ApiException`               | The API answered with an error: `NotFoundException`, `UnprocessableEntityException`, `ConflictException`... See `getStatusCode()` and `isTemporary()`. |
| `NetworkException`           | No answer after the retries. Retry later with the same idempotency key.                  |

Reads and writes sent with an idempotency key are retried on network errors, 429 and 5xx. Every create, confirm and cancel sends a key; one is generated if you give none.

## Webhooks

```java
JsonNode event = Webhook.constructEvent(rawBody, request.getHeader("Tassi-Signature"), webhookSecret);
```

Pass the raw body, before any JSON parsing. A bad or old signature throws `SignatureVerificationException`.

## Documentation

API reference and guides: [docs.tassi.pro](https://docs.tassi.pro).

## License

MIT
