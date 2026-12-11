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

  /** The value as a number, if it is a number or a numeric string. */
  static Double numeric(Object value) {
    if (value instanceof Number) {
      return ((Number) value).doubleValue();
    }
    if (value instanceof String) {
      try {
        return Double.valueOf(((String) value).trim());
      } catch (NumberFormatException e) {
        return null;
      }
    }
    return null;
  }

  static boolean isBlank(Object value) {
    return value == null || value.toString().trim().isEmpty();
  }
}
