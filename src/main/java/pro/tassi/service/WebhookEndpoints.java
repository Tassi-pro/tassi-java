package pro.tassi.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pro.tassi.RequestOptions;
import pro.tassi.WebhookEndpointStatus;
import pro.tassi.exception.InvalidParametersException;
import pro.tassi.http.HttpTransport;

public final class WebhookEndpoints extends AbstractService {
  /** Subscribes an endpoint to every event type. */
  public static final List<String> ALL_EVENTS = Collections.singletonList("*");

  private static final String PATH = "/webhook_endpoints";

  public WebhookEndpoints(HttpTransport transport) {
    super(transport);
  }

  /**
   * @return {@code {webhook_endpoints: [...]}}
   */
  public JsonNode list() {
    return transport.call("GET", PATH).send();
  }

  /** Same as {@link #create(String, RequestOptions)} with no option. */
  public JsonNode create(String url) {
    return create(url, RequestOptions.empty());
  }

  /**
   * Options: {@code enabledEvents} (all events by default), {@code description}, {@code
   * idempotencyKey}. Only this response holds the full secret.
   *
   * @return {@code {webhook_endpoint: {..., secret}}}
   */
  public JsonNode create(String url, RequestOptions options) {
    if (url == null || !url.startsWith("https://")) {
      throw new InvalidParametersException("A webhook URL must start with https://");
    }

    Map<String, Object> body = new LinkedHashMap<>();
    body.put("url", url);
    body.put(
        "enabled_events",
        new ArrayList<>(options.enabledEvents() != null ? options.enabledEvents() : ALL_EVENTS));
    if (options.description() != null) {
      body.put("description", options.description());
    }

    return transport.call("POST", PATH).body(body).idempotencyKey(key(options)).send();
  }

  /**
   * @return {@code {webhook_endpoint: {...}}}
   */
  public JsonNode get(long id) {
    return transport.call("GET", PATH + "/" + id(id)).send();
  }

  /**
   * Changes the URL, the events, the description or the status.
   *
   * @param changes any of {@code url}, {@code description}, {@code enabled_events}, {@code status}
   */
  public JsonNode update(long id, Map<String, Object> changes) {
    return transport.call("PATCH", PATH + "/" + id(id)).body(changes).retryable(true).send();
  }

  /** Re-enables an endpoint disabled after 3 days of failures. */
  public JsonNode enable(long id) {
    Map<String, Object> changes = new LinkedHashMap<>();
    changes.put("status", WebhookEndpointStatus.ENABLED);
    return update(id, changes);
  }

  public void delete(long id) {
    transport.call("DELETE", PATH + "/" + id(id)).retryable(true).send();
  }

  /** Same as {@link #rollSecret(long, RequestOptions)} with no option. */
  public JsonNode rollSecret(long id) {
    return rollSecret(id, RequestOptions.empty());
  }

  /**
   * New secret, active immediately: pass both the old and the new one to {@code
   * Webhook.constructEvent()} during the switchover. Option: {@code idempotencyKey}.
   *
   * @return {@code {webhook_endpoint: {..., secret}}}
   */
  public JsonNode rollSecret(long id, RequestOptions options) {
    return transport
        .call("POST", PATH + "/" + id(id) + "/roll_secret")
        .idempotencyKey(key(options))
        .send();
  }

  /** Sends a signed {@code ping} event right away, without retries. */
  public JsonNode test(long id) {
    return transport.call("POST", PATH + "/" + id(id) + "/test").retryable(false).send();
  }
}
