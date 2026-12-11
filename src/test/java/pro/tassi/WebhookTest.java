package pro.tassi;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import pro.tassi.exception.InvalidParametersException;
import pro.tassi.exception.SignatureVerificationException;

class WebhookTest {
  // Same test vector as the PHP library: signature computed independently with openssl.
  private static final String SECRET = "whsec_5b0d6c0f2a7e4e1c9d8b3a2f6e7c1d0a9b8c7d6e5f4a3b2c";
  private static final long NOW = 1762871525L;
  private static final String PAYLOAD =
      "{\"id\":4812,\"type\":\"package.delivered\",\"created_at\":\"2026-11-11T14:32:05Z\","
          + "\"data\":{\"object\":{\"object\":\"package\",\"id\":22,\"status\":\"delivered\","
          + "\"updated_at\":\"2026-11-11T14:32:04.000Z\"}}}";

  // Test vector published at https://docs.tassi.pro/fr/webhooks/signatures.
  private static final long DOCS_TIMESTAMP = 1794407525L;
  private static final String DOCS_BODY =
      "{\"id\":4812,\"type\":\"package.delivered\",\"created_at\":\"2026-11-11T14:32:05Z\","
          + "\"data\":{\"object\":{\"object\":\"package\",\"id\":22,"
          + "\"tracking_number\":\"TRK_0D71B5A9E0AAD29F\",\"status\":\"delivered\","
          + "\"previous_status\":\"out_for_delivery\"}}}";
  private static final String DOCS_HEADER =
      "t="
          + DOCS_TIMESTAMP
          + ",v1=689412a880a8aaacdc601e0ee77bdb8cbc3500c6491489d6c085dc9a86c90b2c";

  private static String header(String secret) {
    return Webhook.signatureHeader(PAYLOAD, NOW, secret);
  }

  private static void verify(String payload, String header, String secret, long now) {
    Webhook.verify(
        payload, header, Collections.singletonList(secret), Webhook.DEFAULT_TOLERANCE, now);
  }

  @Test
  void acceptsTheExamplePublishedInTheDocumentation() {
    assertDoesNotThrow(() -> verify(DOCS_BODY, DOCS_HEADER, SECRET, DOCS_TIMESTAMP));
  }

  @Test
  void rejectsTheSameBodyModifiedByASingleCharacter() {
    String tampered = DOCS_BODY.replace("\"id\":22", "\"id\":23");

    assertThrows(
        SignatureVerificationException.class,
        () -> verify(tampered, DOCS_HEADER, SECRET, DOCS_TIMESTAMP));
  }

  @Test
  void computesTheSameSignatureAsOpensslAndThePhpLib() {
    assertEquals(
        "87265452db7b1de5e4f0610ebe5566ecd017ea4e596a824f3b1c79f29f1e41ef",
        Webhook.sign(PAYLOAD, NOW, SECRET));
  }

  @Test
  void acceptsAValidWebhook() {
    JsonNode event =
        Webhook.constructEvent(
            PAYLOAD, header(SECRET), Collections.singletonList(SECRET), 300, NOW + 10);

    assertEquals(4812, event.get("id").asInt());
    assertEquals("package.delivered", event.get("type").asText());
  }

  @Test
  void usesTheCurrentTimeByDefault() {
    long now = java.time.Instant.now().getEpochSecond();
    String current = Webhook.signatureHeader(PAYLOAD, now, SECRET);

    assertEquals(
        "package.delivered", Webhook.constructEvent(PAYLOAD, current, SECRET).get("type").asText());
    assertThrows(
        SignatureVerificationException.class,
        () -> Webhook.constructEvent(PAYLOAD, header(SECRET), SECRET));
  }

  @Test
  void toleratesSpacesAndUppercase() {
    String sig = Webhook.sign(PAYLOAD, NOW, SECRET).toUpperCase();

    assertDoesNotThrow(() -> verify(PAYLOAD, "t=" + NOW + ", v1=" + sig, SECRET, NOW));
  }

  @Test
  void rejectsAWrongSecret() {
    assertThrows(
        SignatureVerificationException.class,
        () -> verify(PAYLOAD, header(SECRET), "whsec_other", NOW));
  }

  @Test
  void rejectsAReEncodedBody() {
    String reencoded = PAYLOAD.replace(",\"type\"", ", \"type\"");

    assertThrows(
        SignatureVerificationException.class, () -> verify(reencoded, header(SECRET), SECRET, NOW));
  }

  @Test
  void rejectsAWebhookThatIsTooOld() {
    SignatureVerificationException e =
        assertThrows(
            SignatureVerificationException.class,
            () -> verify(PAYLOAD, header(SECRET), SECRET, NOW + 301));

    assertTrue(e.getMessage().contains("Timestamp"));
  }

  @Test
  void acceptsTheOldAndTheNewSecretDuringARotation() {
    assertDoesNotThrow(
        () ->
            Webhook.verify(
                PAYLOAD,
                header("whsec_new"),
                Arrays.asList(SECRET, "whsec_new"),
                Webhook.DEFAULT_TOLERANCE,
                NOW));
  }

  @Test
  void acceptsSeveralSecretsAsVarargsOrAList() {
    String header =
        Webhook.signatureHeader(PAYLOAD, java.time.Instant.now().getEpochSecond(), "whsec_new");

    assertDoesNotThrow(() -> Webhook.verify(PAYLOAD, header, "whsec_old", "whsec_new"));
    assertEquals(
        4812,
        Webhook.constructEvent(PAYLOAD, header, List.of("whsec_old", "whsec_new"))
            .get("id")
            .asInt());
  }

  @Test
  void treatsAMissingSecretAsAConfigurationError() {
    assertThrows(InvalidParametersException.class, () -> verify(PAYLOAD, header(SECRET), "", NOW));
    assertThrows(
        InvalidParametersException.class, () -> verify(PAYLOAD, header(SECRET), null, NOW));
    assertThrows(
        InvalidParametersException.class,
        () -> Webhook.constructEvent(PAYLOAD, header(SECRET), ""));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"t=1762871525", "v1=abc", "t=abc,v1=abc"})
  void rejectsAMalformedHeader(String bad) {
    assertThrows(SignatureVerificationException.class, () -> verify(PAYLOAD, bad, SECRET, NOW));
  }

  @Test
  void rejectsASignedBodyThatIsNotATassiEvent() {
    String body = "{\"hello\":\"world\"}";
    String header = Webhook.signatureHeader(body, NOW, SECRET);

    assertThrows(
        SignatureVerificationException.class,
        () -> Webhook.constructEvent(body, header, Collections.singletonList(SECRET), 300, NOW));
  }
}
