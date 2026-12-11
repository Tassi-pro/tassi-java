package pro.tassi;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pro.tassi.TestSupport.fixture;
import static pro.tassi.TestSupport.json;
import static pro.tassi.TestSupport.map;
import static pro.tassi.TestSupport.networkFailure;
import static pro.tassi.TestSupport.parse;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pro.tassi.TestSupport.Fixture;
import pro.tassi.exception.ApiException;
import pro.tassi.exception.ConflictException;
import pro.tassi.exception.InvalidParametersException;
import pro.tassi.exception.NetworkException;
import pro.tassi.exception.UnprocessableEntityException;

class ClientTest {
  @Test
  void sendsTheKeyTheUserAgentAndTheJson() {
    Fixture f = fixture(json(200, "{\"rates\":[],\"international\":false}"));
    java.util.Map<String, Object> params =
        map(
            "pickup_point_id", 109,
            "destination", map("country_code", "BJ"),
            "package", map("weight", 1.2));

    f.client.rates().get(params);

    FakeSender.Call call = f.sender.calls.get(0);
    assertEquals("https://sandbox-api.tassi.pro/rates", call.url());
    assertEquals("POST", call.method);
    assertEquals("Bearer tassi_sec_mkp_test", call.header("Authorization"));
    assertTrue(call.header("User-Agent").matches("^tassi-java/\\d+\\.\\d+\\.\\d+ Java/.+"));
    assertEquals("application/json", call.header("Content-Type"));
    assertEquals(
        parse(
            "{\"pickup_point_id\":109,\"destination\":{\"country_code\":\"BJ\"},\"package\":{\"weight\":1.2}}"),
        parse(call.body));
  }

  @Test
  void appendsTheUserAgentSuffix() {
    Fixture f = fixture(b -> b.userAgentSuffix("my-plugin/1.2.0"), json(200, "{\"wallet\":{}}"));

    f.client.wallet().get();

    assertTrue(f.sender.calls.get(0).header("User-Agent").endsWith(" my-plugin/1.2.0"));
  }

  @Test
  void rejectsAKeyThatIsNotSecret() {
    assertThrows(
        InvalidParametersException.class, () -> TassiClient.builder("tassi_pub_123").build());
    assertThrows(InvalidParametersException.class, () -> TassiClient.builder(null).build());
  }

  @Test
  void rejectsAKeyPastedWithALineBreakWithoutEchoingIt() {
    InvalidParametersException e =
        assertThrows(
            InvalidParametersException.class,
            () -> TassiClient.builder("tassi_sec_mkp_abc\ntassi_sec_mkp_def").build());

    assertTrue(e.getMessage().contains("secret key"));
    assertFalse(e.getMessage().contains("abc"));
  }

  @Test
  void usesTheSandboxByDefault() {
    Fixture f = fixture(json(200, "{\"wallet\":{}}"));
    f.client.wallet().get();

    assertEquals("sandbox-api.tassi.pro", f.sender.calls.get(0).uri.getHost());
  }

  @Test
  void usesTheProductionApi() {
    Fixture f = fixture(b -> b.environment(Environment.PRODUCTION), json(200, "{\"wallet\":{}}"));
    f.client.wallet().get();

    assertEquals("https://api.tassi.pro/marketplace_module/wallet", f.sender.calls.get(0).url());
  }

  @Test
  void rejectsAnUnknownEnvironmentAndABadBaseUrl() {
    assertThrows(
        InvalidParametersException.class,
        () -> TassiClient.builder(TestSupport.KEY).environment(null).build());
    assertThrows(
        InvalidParametersException.class,
        () -> TassiClient.builder(TestSupport.KEY).baseUrl("http://example.com").build());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "http://localhost.evil.com",
        "http://127.0.0.1.evil.com",
        "http://localhost@evil.com",
        "https://",
        "http://",
        "ftp://example.com",
        "example.com",
        ""
      })
  void rejectsLookAlikeAndIncompleteBaseUrls(String url) {
    assertThrows(
        InvalidParametersException.class,
        () -> TassiClient.builder(TestSupport.KEY).baseUrl(url).build());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "https://sandbox-api.tassi.pro",
        "http://localhost",
        "http://localhost:3000",
        "http://127.0.0.1:8080/api"
      })
  void acceptsHttpsAndLocalHttpBaseUrls(String url) {
    assertDoesNotThrow(() -> TassiClient.builder(TestSupport.KEY).baseUrl(url).build());
  }

  @Test
  void rejectsBadTimeoutAndNegativeMaxRetries() {
    assertThrows(
        InvalidParametersException.class,
        () -> TassiClient.builder(TestSupport.KEY).maxRetries(-1).build());
    assertThrows(
        InvalidParametersException.class,
        () -> TassiClient.builder(TestSupport.KEY).timeout(Duration.ZERO).build());
  }

  @Test
  void callsAnOperationTheLibraryDoesNotExposeYet() {
    Fixture f = fixture(json(200, "{\"countries\":[]}"));

    f.client.request(
        "get",
        "countries",
        RequestOptions.builder().queryParams(map("page", 2, "skip", null)).build());

    FakeSender.Call call = f.sender.calls.get(0);
    assertEquals("GET", call.method);
    assertEquals("https://sandbox-api.tassi.pro/countries?page=2", call.url());
  }

  @Test
  void anEmptyBodyGivesAnEmptyObject() {
    Fixture f = fixture(json(204, ""));

    assertEquals(0, f.client.request("DELETE", "/things/1").size());
  }

  // ---- errors ----

  @Test
  void turnsAnApiErrorIntoAnApiException() {
    Fixture f =
        fixture(
            json(
                422,
                "{\"message\":\"No route available (no_carrier_for_segments)\",\"errors\":{}}"));

    UnprocessableEntityException e =
        assertThrows(UnprocessableEntityException.class, () -> f.client.wallet().get());

    assertInstanceOf(ApiException.class, e);
    assertEquals(422, e.getStatusCode());
    assertEquals("No route available (no_carrier_for_segments)", e.getMessage());
  }

  @Test
  void readsAMessageGivenAsAList() {
    Fixture f =
        fixture(json(422, "{\"message\":[\"Name must be filled in\",\"City must be filled in\"]}"));

    ApiException e = assertThrows(ApiException.class, () -> f.client.pickupPoints().create(map()));

    assertEquals(
        Arrays.asList("Name must be filled in", "City must be filled in"), e.getMessages());
    assertEquals("Name must be filled in; City must be filled in", e.getMessage());
  }

  @Test
  void handlesANonJsonErrorBody() {
    Fixture f = fixture(b -> b.maxRetries(0), json(502, "<html>Bad gateway</html>"));

    ApiException e = assertThrows(ApiException.class, () -> f.client.wallet().get());

    assertInstanceOf(pro.tassi.exception.ServerException.class, e);
    assertEquals("HTTP error 502 returned by the Tassi API", e.getMessage());
  }

  // ---- retries ----

  @Test
  void retriesAReadAfterA5xx() {
    Fixture f = fixture(json(503, "{}"), json(500, "{}"), json(200, "{\"wallet\":{}}"));

    f.client.wallet().get();

    assertEquals(3, f.sender.calls.size());
    assertEquals(2, f.sleeps.size());
  }

  @Test
  void givesUpAfterMaxRetries() {
    Fixture f = fixture(json(500, "{}"), json(500, "{}"), json(500, "{}"));

    assertThrows(ApiException.class, () -> f.client.wallet().get());
    assertEquals(3, f.sender.calls.size());
  }

  @Test
  void turnsANetworkFailureIntoANetworkException() {
    Fixture f = fixture(b -> b.maxRetries(0), networkFailure());

    assertThrows(NetworkException.class, () -> f.client.wallet().get());
  }

  @Test
  void neverRetriesA4xx() {
    Fixture f = fixture(json(422, "{\"message\":\"Insufficient funds\"}"));

    assertThrows(
        ApiException.class,
        () ->
            f.client
                .shipments()
                .confirm(
                    614, RequestOptions.builder().idempotencyKey("order-1042-confirm").build()));
    assertEquals(1, f.sender.calls.size());
  }

  @Test
  void honorsRetryAfter() {
    Fixture f = fixture(json(429, "{}", "Retry-After", "3"), json(200, "{\"wallet\":{}}"));

    f.client.wallet().get();

    assertEquals(Collections.singletonList(3000L), f.sleeps);
  }

  @Test
  void capsAHugeRetryAfter() {
    Fixture f =
        fixture(
            json(503, "{}", "Retry-After", "99999999999999999999"), json(200, "{\"wallet\":{}}"));

    f.client.wallet().get();

    assertEquals(30_000L, f.sleeps.get(0));
  }

  @Test
  void capsTheWaitAndBacksOffWithJitter() {
    Fixture f =
        fixture(
            b -> b.maxRetries(3),
            json(503, "{}", "Retry-After", "86400"),
            json(503, "{}"),
            json(503, "{}"),
            json(200, "{\"wallet\":{}}"));

    f.client.wallet().get();

    assertEquals(30_000L, f.sleeps.get(0));
    assertTrue(f.sleeps.get(1) >= 800 && f.sleeps.get(1) <= 1200); // 1 s +-20 %
    assertTrue(f.sleeps.get(2) >= 1600 && f.sleeps.get(2) <= 2400); // 2 s +-20 %
  }

  @Test
  void retriesA409SentWithAnIdempotencyKey() {
    Fixture f = fixture(json(409, "{\"message\":\"In progress\"}"), json(200, "{\"package\":{}}"));

    f.client
        .shipments()
        .confirm(12, RequestOptions.builder().idempotencyKey("order-1-confirm").build());

    assertEquals(2, f.sender.calls.size());
  }

  @Test
  void neverRetriesAPlainConflict() {
    Fixture f = fixture(json(409, "{\"message\":\"Endpoint disabled\",\"errors\":{}}"));

    ConflictException e =
        assertThrows(ConflictException.class, () -> f.client.webhookEndpoints().test(3));

    assertFalse(e.isTemporary());
    assertEquals(1, f.sender.calls.size());
  }

  @Test
  void doesNotRetryAWriteWithoutIdempotencyKey() {
    Fixture f = fixture(json(503, "{}"), json(200, "{}"));

    assertThrows(
        ApiException.class,
        () ->
            f.client.request(
                "POST", "/things", RequestOptions.builder().body(map("a", 1)).build()));
    assertEquals(1, f.sender.calls.size());
  }

  @Test
  void treatsA404OnAReplayedDeleteAsAlreadyDeleted() {
    Fixture f = fixture(networkFailure(), json(404, "{\"message\":\"Not found\"}"));

    f.client.webhookEndpoints().delete(3);

    assertEquals(2, f.sender.calls.size());
  }

  @Test
  void stillFailsOnAFirst404() {
    Fixture f = fixture(json(404, "{\"message\":\"Not found\"}"));

    assertThrows(
        pro.tassi.exception.NotFoundException.class, () -> f.client.webhookEndpoints().delete(3));
  }

  @Test
  void aSuccessfulBodyThatIsNotAnObjectIsWrapped() {
    Fixture f = fixture(json(200, "[1,2]"));

    JsonNode result = f.client.request("GET", "/list");

    assertEquals(2, result.get("value").size());
    assertNull(result.get("other"));
  }
}
