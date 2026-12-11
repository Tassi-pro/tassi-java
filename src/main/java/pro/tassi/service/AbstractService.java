package pro.tassi.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import pro.tassi.IdempotencyKey;
import pro.tassi.RequestOptions;
import pro.tassi.exception.InvalidParametersException;
import pro.tassi.http.HttpTransport;

/** Services return the API JSON as is, as a Jackson {@link JsonNode}. */
abstract class AbstractService {
  final HttpTransport transport;

  AbstractService(HttpTransport transport) {
    this.transport = transport;
  }

  static String id(long id) {
    if (id <= 0) {
      throw new InvalidParametersException("An id must be a positive integer.");
    }
    return Long.toString(id);
  }

  /** The key of the options, checked, or a random one. */
  static String key(RequestOptions options) {
    return options.idempotencyKey() != null
        ? IdempotencyKey.check(options.idempotencyKey())
        : IdempotencyKey.random();
  }

  /** The value as a Map, or null when it is not one. */
  @SuppressWarnings("unchecked")
  static Map<String, Object> asMap(Object value) {
    return value instanceof Map ? (Map<String, Object>) value : null;
  }

  /** The value as a finite number, if it is a number or a numeric string. */
  static Double numeric(Object value) {
    if (value instanceof Number) {
      double number = ((Number) value).doubleValue();
      return Double.isNaN(number) || Double.isInfinite(number) ? null : number;
    }
    if (value instanceof String) {
      try {
        Double number = Double.valueOf(((String) value).trim());
        return number.isNaN() || number.isInfinite() ? null : number;
      } catch (NumberFormatException e) {
        return null;
      }
    }
    return null;
  }

  /** The first element of an array of options or rates with this {@code option_type}, or null. */
  static JsonNode findByOptionType(JsonNode options, String optionType) {
    for (JsonNode option : options) {
      if (optionType.equals(option.path("option_type").asText(null))) {
        return option;
      }
    }
    return null;
  }

  static boolean isBlank(Object value) {
    return value == null || value.toString().trim().isEmpty();
  }
}
