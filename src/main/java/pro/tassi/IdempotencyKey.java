package pro.tassi;

import java.security.SecureRandom;
import java.util.regex.Pattern;
import pro.tassi.exception.InvalidParametersException;

/**
 * Idempotency-Key for POST, PUT and PATCH requests. Sending the same key again makes Tassi return
 * the first result instead of creating a duplicate. The response is stored for 24 h, including a
 * 4xx error. A 5xx is not stored.
 */
public final class IdempotencyKey {
  public static final int MAX_LENGTH = 255;
  private static final int RANDOM_BYTES = 16;
  private static final Pattern PRINTABLE_ASCII = Pattern.compile("[\\x21-\\x7E]+");
  private static final SecureRandom RANDOM = new SecureRandom();

  private IdempotencyKey() {}

  /** A random key (32 hex characters). */
  public static String random() {
    byte[] bytes = new byte[RANDOM_BYTES];
    RANDOM.nextBytes(bytes);
    StringBuilder hex = new StringBuilder(RANDOM_BYTES * 2);
    for (byte b : bytes) {
      hex.append(String.format("%02x", b));
    }
    return hex.toString();
  }

  /** Stable key for one step of an order: "order-1042-confirm". */
  public static String forOrder(String orderReference, String step) {
    return forOrder(orderReference, step, 1);
  }

  /**
   * Stable key for one step of an order. After fixing a 4xx error, pass attempt = 2 to get a new
   * key: the old one would replay the error for 24 h.
   */
  public static String forOrder(String orderReference, String step, int attempt) {
    String safe = orderReference.replaceAll("[^A-Za-z0-9._-]+", "-").replaceAll("^-+|-+$", "");
    return check("order-" + safe + "-" + step + (attempt > 1 ? "-" + attempt : ""));
  }

  /** Returns the key if it is valid for the API, throws {@link InvalidParametersException}. */
  public static String check(String key) {
    if (key == null || key.length() > MAX_LENGTH || !PRINTABLE_ASCII.matcher(key).matches()) {
      throw new InvalidParametersException(
          "An Idempotency-Key must be between 1 and 255 printable ASCII characters long.");
    }
    return key;
  }
}
