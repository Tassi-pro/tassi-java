package pro.tassi;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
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
  private static final String TIMESTAMP_KEY = "t";
  private static final String SIGNATURE_KEY = "v1";

  /** Default gap accepted between the signature timestamp and now: 5 minutes. */
  public static final long DEFAULT_TOLERANCE = 300;

  private Webhook() {}

  /** Verifies, then decodes the event {@code {id, type, created_at, data: {object: {...}}}}. */
  public static JsonNode constructEvent(String payload, String signatureHeader, String secret) {
    return constructEvent(payload, signatureHeader, Collections.singletonList(secret));
  }

  /** Same, with several secrets: pass the old and the new one during a rotation. */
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

  /** Verifies a webhook signature. Pass the RAW body, before any JSON parsing. */
  public static void verify(String payload, String signatureHeader, String secret) {
    verify(payload, signatureHeader, Collections.singletonList(secret));
  }

  /** Same, with several secrets: pass the old and the new one during a rotation. */
  public static void verify(String payload, String signatureHeader, List<String> secrets) {
    verify(payload, signatureHeader, secrets, DEFAULT_TOLERANCE, Instant.now().getEpochSecond());
  }

  /**
   * @param toleranceSeconds maximum accepted gap between the timestamp and {@code nowEpochSeconds}
   * @param nowEpochSeconds current time in Unix seconds (a parameter for tests)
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

    ParsedHeader header = parseHeader(signatureHeader == null ? "" : signatureHeader);
    if (Math.abs(nowEpochSeconds - header.timestamp) > toleranceSeconds) {
      throw new SignatureVerificationException(
          "Timestamp outside tolerance: webhook too old, replayed, or server clock out of sync.");
    }

    for (String secret : candidates) {
      byte[] expected = sign(payload, header.timestamp, secret).getBytes(StandardCharsets.UTF_8);
      for (String signature : header.signatures) {
        // Constant-time comparison: the response time leaks nothing about the expected signature.
        if (MessageDigest.isEqual(expected, signature.getBytes(StandardCharsets.UTF_8))) {
          return;
        }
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
      StringBuilder hex = new StringBuilder(digest.length * 2);
      for (byte b : digest) {
        hex.append(String.format("%02x", b));
      }
      return hex.toString();
    } catch (NoSuchAlgorithmException | InvalidKeyException e) {
      throw new IllegalStateException("HMAC-SHA256 is not available", e);
    }
  }

  /** Builds a complete Tassi-Signature header value. For tests of your own handler. */
  public static String signatureHeader(String payload, long timestamp, String secret) {
    return TIMESTAMP_KEY
        + "="
        + timestamp
        + ","
        + SIGNATURE_KEY
        + "="
        + sign(payload, timestamp, secret);
  }

  private static ParsedHeader parseHeader(String header) {
    Long timestamp = null;
    List<String> signatures = new ArrayList<>();
    for (String part : header.split(",")) {
      int separator = part.indexOf('=');
      if (separator == -1) {
        continue;
      }
      String key = part.substring(0, separator).trim();
      String value = part.substring(separator + 1).trim();
      if (TIMESTAMP_KEY.equals(key) && value.matches("\\d{1,18}")) {
        timestamp = Long.parseLong(value);
      } else if (SIGNATURE_KEY.equals(key) && !value.isEmpty()) {
        signatures.add(value.toLowerCase(Locale.ROOT));
      }
    }
    if (timestamp == null || signatures.isEmpty()) {
      throw new SignatureVerificationException("Tassi-Signature header missing or malformed.");
    }
    return new ParsedHeader(timestamp, signatures);
  }

  private static final class ParsedHeader {
    final long timestamp;
    final List<String> signatures;

    ParsedHeader(long timestamp, List<String> signatures) {
      this.timestamp = timestamp;
      this.signatures = signatures;
    }
  }
}
