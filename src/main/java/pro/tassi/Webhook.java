package pro.tassi;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import pro.tassi.exception.InvalidParametersException;
import pro.tassi.exception.SignatureVerificationException;
import pro.tassi.http.Json;

/**
 * Verification of Tassi webhooks.
 *
 * <p>Header format: {@code Tassi-Signature: t=<unix seconds>,v1=<hex HMAC-SHA256>}. The HMAC covers
 * {@code <t>.<raw body>}, so the RAW body must be verified, before any JSON parsing.
 */
public final class Webhook {
  private static final String ALGORITHM = "HmacSHA256";
  private static final Pattern TIMESTAMP = Pattern.compile("\\d{1,18}");

  /** Default gap accepted between the signature timestamp and now: 5 minutes. */
  public static final long DEFAULT_TOLERANCE = 300;

  private Webhook() {}

  /**
   * Verifies, then decodes the event {@code {id, type, created_at, data: {object: {...}}}}. Pass
   * several secrets (the old and the new one) during a rotation.
   */
  public static JsonNode constructEvent(String payload, String signatureHeader, String... secrets) {
    return constructEvent(payload, signatureHeader, Arrays.asList(secrets));
  }

  /** Same, with the secrets as a list. */
  public static JsonNode constructEvent(
      String payload, String signatureHeader, List<String> secrets) {
    return constructEvent(
        payload, signatureHeader, secrets, DEFAULT_TOLERANCE, Instant.now().getEpochSecond());
  }

  /**
   * @param toleranceSeconds maximum accepted gap between the timestamp and {@code nowEpochSeconds}
   * @param nowEpochSeconds current time in Unix seconds (a parameter for tests)
   */
  public static JsonNode constructEvent(
      String payload,
      String signatureHeader,
      List<String> secrets,
      long toleranceSeconds,
      long nowEpochSeconds) {
    verify(payload, signatureHeader, secrets, toleranceSeconds, nowEpochSeconds);

    JsonNode event;
    try {
      event = Json.MAPPER.readTree(payload);
    } catch (JsonProcessingException e) {
      throw new SignatureVerificationException(
          "Unreadable webhook body: " + e.getOriginalMessage(), e);
    }
    if (event == null
        || !event.isObject()
        || !event.hasNonNull("id")
        || !event.hasNonNull("type")) {
      throw new SignatureVerificationException("The webhook body is not a Tassi event.");
    }
    return event;
  }

  /**
   * Verifies a webhook signature. Pass the RAW body, before any JSON parsing, and several secrets
   * (the old and the new one) during a rotation.
   */
  public static void verify(String payload, String signatureHeader, String... secrets) {
    verify(
        payload,
        signatureHeader,
        Arrays.asList(secrets),
        DEFAULT_TOLERANCE,
        Instant.now().getEpochSecond());
  }

  /**
   * @param toleranceSeconds maximum accepted gap between the timestamp and {@code nowEpochSeconds}
   * @param nowEpochSeconds current time in Unix seconds (a parameter for tests)
   * @throws InvalidParametersException if no secret is given (a configuration error)
   * @throws SignatureVerificationException if the header, the timestamp or the signature is bad
   */
  public static void verify(
      String payload,
      String signatureHeader,
      List<String> secrets,
      long toleranceSeconds,
      long nowEpochSeconds) {
    List<String> candidates = new ArrayList<>();
    for (String secret : secrets) {
      if (secret != null && !secret.isEmpty()) {
        candidates.add(secret);
      }
    }
    if (candidates.isEmpty()) {
      throw new InvalidParametersException("No webhook secret provided.");
    }

    Long timestamp = null;
    List<String> signatures = new ArrayList<>();
    for (String part : (signatureHeader == null ? "" : signatureHeader).split(",")) {
      String[] pair = part.split("=", 2);
      if (pair.length < 2) {
        continue;
      }
      String key = pair[0].trim();
      String value = pair[1].trim();
      if ("t".equals(key) && TIMESTAMP.matcher(value).matches()) {
        timestamp = Long.parseLong(value);
      } else if ("v1".equals(key) && !value.isEmpty()) {
        signatures.add(value.toLowerCase(Locale.ROOT));
      }
    }
    if (timestamp == null || signatures.isEmpty()) {
      throw new SignatureVerificationException("Tassi-Signature header missing or malformed.");
    }
    if (Math.abs(nowEpochSeconds - timestamp) > toleranceSeconds) {
      throw new SignatureVerificationException(
          "Timestamp outside tolerance: webhook too old, replayed, or server clock out of sync.");
    }

    for (String secret : candidates) {
      byte[] expected = sign(payload, timestamp, secret).getBytes(StandardCharsets.UTF_8);
      // Constant-time comparison: the response time leaks nothing about the expected signature.
      if (signatures.stream()
          .anyMatch(s -> MessageDigest.isEqual(expected, s.getBytes(StandardCharsets.UTF_8)))) {
        return;
      }
    }
    throw new SignatureVerificationException(
        "Invalid signature: wrong secret, or body modified before verification (the raw body is"
            + " required).");
  }

  /** Computes the expected signature (hex). Also useful for writing tests. */
  public static String sign(String payload, long timestamp, String secret) {
    try {
      Mac mac = Mac.getInstance(ALGORITHM);
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));
      byte[] digest = mac.doFinal((timestamp + "." + payload).getBytes(StandardCharsets.UTF_8));
      return String.format("%064x", new BigInteger(1, digest));
    } catch (NoSuchAlgorithmException | InvalidKeyException e) {
      throw new IllegalStateException("HMAC-SHA256 is not available", e);
    }
  }

  /** Builds a complete Tassi-Signature header value. For tests of your own handler. */
  public static String signatureHeader(String payload, long timestamp, String secret) {
    return "t=" + timestamp + ",v1=" + sign(payload, timestamp, secret);
  }
}
