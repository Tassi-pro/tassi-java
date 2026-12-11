package pro.tassi;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Amounts as decimal strings ("11.35"), never as floats.
 *
 * <p>The API returns most amounts as strings. The ones it returns as numbers (wallet balance) are
 * converted by the library with {@link #normalize(Object)}.
 */
public final class Amount {
  private static final Pattern PATTERN = Pattern.compile("^(-?)(\\d+)(?:\\.(\\d+))?$");
  private static final int MAX_DECIMALS = 2;

  private Amount() {}

  /**
   * Converts an amount received from the API to a string. Numbers are rounded to the cent.
   *
   * @param value null, a String, a Number or a Jackson JsonNode
   * @return the amount as a string, or null
   */
  public static String normalize(Object value) {
    if (value instanceof JsonNode) {
      JsonNode node = (JsonNode) value;
      if (node.isNull() || node.isMissingNode()) {
        return null;
      }
      if (node.isTextual()) {
        return node.asText();
      }
      if (node.isNumber()) {
        return format(node.decimalValue());
      }
      throw new IllegalArgumentException("Unexpected amount: " + node.getNodeType());
    }
    if (value == null) {
      return null;
    }
    if (value instanceof String) {
      return (String) value;
    }
    if (value instanceof BigDecimal) {
      return format((BigDecimal) value);
    }
    if (value instanceof Double || value instanceof Float) {
      return format(BigDecimal.valueOf(((Number) value).doubleValue()));
    }
    if (value instanceof Number) {
      return format(new BigDecimal(value.toString()));
    }
    throw new IllegalArgumentException("Unexpected amount: " + value.getClass().getSimpleName());
  }

  /** "11.35" gives 1135. Allows comparing or adding without floats. */
  public static long toCents(String amount) {
    Matcher m = PATTERN.matcher(amount.trim());
    if (!m.matches()) {
      throw new IllegalArgumentException("Invalid amount: \"" + amount + "\"");
    }
    String decimals = m.group(3) == null ? "" : m.group(3).replaceAll("0+$", "");
    if (decimals.length() > MAX_DECIMALS) {
      throw new IllegalArgumentException("Amount with more than 2 decimals: \"" + amount + "\"");
    }
    while (decimals.length() < MAX_DECIMALS) {
      decimals += "0";
    }
    long cents = Long.parseLong(m.group(2)) * 100 + Long.parseLong(decimals);
    return "-".equals(m.group(1)) ? -cents : cents;
  }

  /** 1135 gives "11.35". */
  public static String fromCents(long cents) {
    return format(BigDecimal.valueOf(cents, 2));
  }

  /** "11.3" equals "11.30". */
  public static boolean equals(String a, String b) {
    return toCents(a) == toCents(b);
  }

  private static String format(BigDecimal value) {
    return value.setScale(MAX_DECIMALS, RoundingMode.HALF_UP).toPlainString();
  }
}
