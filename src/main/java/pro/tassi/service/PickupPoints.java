package pro.tassi.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.Map;
import pro.tassi.RequestOptions;
import pro.tassi.http.HttpTransport;

public final class PickupPoints extends AbstractService {
  private static final String PATH = "/marketplace_module/pickup_points";

  public PickupPoints(HttpTransport transport) {
    super(transport);
  }

  /** Same as {@link #list(RequestOptions)} with no option. */
  public JsonNode list() {
    return list(RequestOptions.empty());
  }

  /**
   * Options: {@code page}, {@code serviceableOnly} (only the points a carrier currently serves).
   *
   * @return {@code {pickup_points: [...], meta: {...}}}
   */
  public JsonNode list(RequestOptions options) {
    Map<String, Object> query = new LinkedHashMap<>();
    query.put("page", options.page());
    query.put("serviceable", options.serviceableOnly() ? "1" : null);

    return transport.call("GET", PATH).query(query).send();
  }

  /**
   * @return {@code {pickup_point: {...}}}
   */
  public JsonNode get(long id) {
    return transport.call("GET", PATH + "/" + id(id)).send();
  }

  /** Same as {@link #create(Map, RequestOptions)} with no option. */
  public JsonNode create(Map<String, Object> pickupPoint) {
    return create(pickupPoint, RequestOptions.empty());
  }

  /**
   * Option: {@code idempotencyKey}.
   *
   * @param pickupPoint {@code name}, {@code address}, {@code city} and {@code country_id} are
   *     required
   * @return {@code {pickup_point: {...}}}
   */
  public JsonNode create(Map<String, Object> pickupPoint, RequestOptions options) {
    return transport.call("POST", PATH).body(wrap(pickupPoint)).idempotencyKey(key(options)).send();
  }

  /**
   * @return {@code {pickup_point: {...}}}
   */
  public JsonNode update(long id, Map<String, Object> pickupPoint) {
    // A PUT sets the same values again: replaying it is safe.
    return transport
        .call("PUT", PATH + "/" + id(id))
        .body(wrap(pickupPoint))
        .retryable(true)
        .send();
  }

  public JsonNode delete(long id) {
    return transport.call("DELETE", PATH + "/" + id(id)).retryable(true).send();
  }

  private static Map<String, Object> wrap(Map<String, Object> pickupPoint) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("pickup_point", pickupPoint);
    return body;
  }
}
