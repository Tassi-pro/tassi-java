package pro.tassi.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import pro.tassi.exception.InvalidParametersException;
import pro.tassi.http.HttpTransport;

public final class Rates extends AbstractService {
  public Rates(HttpTransport transport) {
    super(transport);
  }

  /**
   * Prices of the delivery options. The {@code total_price} of each option is the amount to charge:
   * it is held on the wallet at confirmation.
   *
   * @param params {@code pickup_point_id}, {@code destination} (with {@code country_code}) and
   *     {@code package} (with {@code weight})
   * @return {@code {rates: [...], weights: {...}, international: bool}}
   */
  public JsonNode get(Map<String, Object> params) {
    List<String> problems = new ArrayList<>();
    if (params.get("pickup_point_id") == null) {
      problems.add("The pickup point is required.");
    }
    Map<String, Object> destination = asMap(params.get("destination"));
    if (destination == null || isBlank(destination.get("country_code"))) {
      problems.add("The destination country is required.");
    }
    Map<String, Object> pack = asMap(params.get("package"));
    Double weight = pack == null ? null : numeric(pack.get("weight"));
    if (weight == null || weight <= 0) {
      problems.add("The package weight must be greater than 0 kg.");
    }
    if (!problems.isEmpty()) {
      throw new InvalidParametersException(problems);
    }

    // Creates nothing: safe to retry without a key.
    return transport.call("POST", "/rates").body(params).retryable(true).send();
  }

  /**
   * Finds the express, economy or standard option in a {@link #get(Map)} response.
   *
   * @return the rate, or null
   */
  public static JsonNode find(JsonNode ratesResponse, String optionType) {
    for (JsonNode rate : ratesResponse.path("rates")) {
      if (optionType.equals(rate.path("option_type").asText(null))) {
        return rate;
      }
    }
    return null;
  }

  /**
   * Cache key: same point, same destination, weight rounded to 0.1 kg.
   *
   * @param params the same parameters as {@link #get(Map)}
   */
  public static String cacheKey(Map<String, Object> params) {
    Map<String, Object> d = asMap(params.get("destination"));
    d = d != null ? d : java.util.Collections.emptyMap();
    Map<String, Object> pack = asMap(params.get("package"));
    pack = pack != null ? pack : java.util.Collections.emptyMap();

    Double latitude = numeric(d.get("latitude"));
    Double longitude = numeric(d.get("longitude"));
    String place;
    if (latitude != null && longitude != null) {
      place = String.format(Locale.ROOT, "%.3f,%.3f", latitude, longitude);
    } else {
      place =
          (str(d.get("postal_code")) + "|" + str(d.get("city")) + "|" + str(d.get("address")))
              .trim()
              .toLowerCase(Locale.ROOT);
    }
    Double weight = numeric(pack.get("weight"));
    double rounded = Math.round((weight == null ? 0 : weight) * 10) / 10.0;

    String raw =
        String.join(
            "#",
            Arrays.asList(
                str(params.get("pickup_point_id")),
                str(d.get("country_code")).toUpperCase(Locale.ROOT),
                place,
                String.format(Locale.ROOT, "%.1f", rounded),
                str(pack.get("dimensions"))));
    return "tassi_rates_" + sha256(raw);
  }

  private static String str(Object value) {
    return value == null ? "" : value.toString();
  }

  private static String sha256(String value) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
      StringBuilder hex = new StringBuilder();
      for (byte b : digest) {
        hex.append(String.format("%02x", b));
      }
      return hex.toString();
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 is not available", e);
    }
  }
}
