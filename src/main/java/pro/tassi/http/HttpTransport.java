package pro.tassi.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.LongConsumer;
import java.util.regex.Pattern;
import pro.tassi.exception.ApiException;
import pro.tassi.exception.NetworkException;
import pro.tassi.exception.TassiException;

/**
 * Sends requests to the Tassi API: authentication, retries with backoff and error mapping.
 *
 * <p>Internal: use the resources of {@code TassiClient}.
 */
public final class HttpTransport {
  /** Backoff between retries: 0.5 s, 1 s, 2 s... capped at 8 s, +-20 % jitter. */
  private static final long BACKOFF_BASE_MS = 500;

  private static final long BACKOFF_MAX_MS = 8_000;
  private static final double BACKOFF_JITTER = 0.2;

  /** Upper bound for any wait, including a server-sent Retry-After. */
  private static final long MAX_WAIT_MS = 30_000;

  private static final Set<Integer> RETRYABLE_STATUSES =
      Collections.unmodifiableSet(new HashSet<>(Arrays.asList(429, 500, 502, 503, 504)));
  private static final Pattern DIGITS = Pattern.compile("^\\d+$");

  private final String apiKey;
  private final String baseUrl;
  private final HttpSender sender;
  private final String userAgent;
  private final Duration timeout;
  private final int maxRetries;
  private final LongConsumer sleeper;

  public HttpTransport(
      String apiKey,
      String baseUrl,
      HttpSender sender,
      String userAgent,
      Duration timeout,
      int maxRetries,
      LongConsumer sleeper) {
    this.apiKey = apiKey;
    this.baseUrl = baseUrl;
    this.sender = sender;
    this.userAgent = userAgent;
    this.timeout = timeout;
    this.maxRetries = maxRetries;
    this.sleeper = sleeper;
  }

  /** Starts a request: {@code transport.call("GET", "/wallet").send()}. */
  public Call call(String method, String path) {
    return new Call(method, path);
  }

  /** One request to send. */
  public final class Call {
    private final String method;
    private final String path;
    private Map<String, Object> query = Collections.emptyMap();
    private Object body;
    private String idempotencyKey;
    private boolean authenticated = true;
    private Boolean retryable;

    private Call(String method, String path) {
      this.method = method;
      this.path = path;
    }

    /** Query parameters; null values are left out. */
    public Call query(Map<String, Object> query) {
      this.query = query != null ? query : Collections.emptyMap();
      return this;
    }

    /** JSON body (a Map, a list...). */
    public Call body(Object body) {
      this.body = body;
      return this;
    }

    public Call idempotencyKey(String idempotencyKey) {
      this.idempotencyKey = idempotencyKey;
      return this;
    }

    /** No API key is sent: public endpoints such as tracking. */
    public Call unauthenticated() {
      this.authenticated = false;
      return this;
    }

    /**
     * Whether the call can be replayed safely. Default: GET, or a write sent with an
     * Idempotency-Key.
     */
    public Call retryable(Boolean retryable) {
      this.retryable = retryable;
      return this;
    }

    public JsonNode send() {
      return execute(this);
    }
  }

  private JsonNode execute(Call call) {
    String method = call.method;
    boolean withKey = call.idempotencyKey != null;
    boolean retryable = call.retryable != null ? call.retryable : "GET".equals(method) || withKey;
    URI uri = buildUri(call.path, call.query);
    Map<String, String> headers = buildHeaders(call);
    String body = encodeBody(call.body);

    for (int attempt = 1; ; attempt++) {
      boolean canRetry = retryable && attempt <= maxRetries;

      HttpResult response;
      try {
        response = sender.send(method, uri, headers, body, timeout);
      } catch (IOException e) {
        // Only transport failures (timeout, DNS, connection reset) are worth retrying.
        if (canRetry) {
          waitBeforeRetry(attempt, null);
          continue;
        }
        throw new NetworkException("Could not reach the Tassi API: " + e.getMessage(), e);
      }

      int status = response.status();
      if (status >= 200 && status < 300) {
        return decode(response.body());
      }

      // A retried DELETE that answers 404 means an earlier attempt already deleted the resource
      // and only its response was lost.
      if (status == 404 && "DELETE".equals(method) && attempt > 1) {
        return JsonNodeFactory.instance.objectNode();
      }

      // 409 = same Idempotency-Key still in progress: worth waiting for, but only then.
      boolean retryableStatus = RETRYABLE_STATUSES.contains(status) || (status == 409 && withKey);
      if (!canRetry || !retryableStatus) {
        throw ApiException.fromResponse(status, response.body(), withKey);
      }
      waitBeforeRetry(attempt, response);
    }
  }

  private URI buildUri(String path, Map<String, Object> query) {
    StringBuilder url = new StringBuilder(baseUrl).append(path);
    Map<String, Object> present = new LinkedHashMap<>();
    query.forEach(
        (name, value) -> {
          if (value != null) {
            present.put(name, value);
          }
        });
    char separator = '?';
    for (Map.Entry<String, Object> entry : present.entrySet()) {
      url.append(separator)
          .append(encode(entry.getKey()))
          .append('=')
          .append(encode(String.valueOf(entry.getValue())));
      separator = '&';
    }
    return URI.create(url.toString());
  }

  private Map<String, String> buildHeaders(Call call) {
    Map<String, String> headers = new LinkedHashMap<>();
    headers.put("Accept", "application/json");
    headers.put("User-Agent", userAgent);
    if (call.authenticated) {
      headers.put("Authorization", "Bearer " + apiKey);
    }
    if (call.idempotencyKey != null) {
      headers.put("Idempotency-Key", call.idempotencyKey);
    }
    if (call.body != null) {
      headers.put("Content-Type", "application/json");
    }
    return headers;
  }

  private static String encodeBody(Object body) {
    if (body == null) {
      return null;
    }
    try {
      return Json.MAPPER.writeValueAsString(body);
    } catch (JsonProcessingException e) {
      throw new TassiException(
          "Request body could not be encoded as JSON: " + e.getOriginalMessage(), e);
    }
  }

  private static JsonNode decode(String raw) {
    if (raw.trim().isEmpty()) {
      return JsonNodeFactory.instance.objectNode();
    }
    try {
      JsonNode data = Json.MAPPER.readTree(raw);
      if (data == null || data.isObject()) {
        return data == null ? JsonNodeFactory.instance.objectNode() : data;
      }
      ObjectNode wrapped = JsonNodeFactory.instance.objectNode();
      wrapped.set("value", data);
      return wrapped;
    } catch (JsonProcessingException e) {
      throw new TassiException(
          "Unreadable API response (invalid JSON): " + e.getOriginalMessage(), e);
    }
  }

  private void waitBeforeRetry(int attempt, HttpResult response) {
    String retryAfter = response != null ? response.header("Retry-After") : null;
    long delay;
    if (retryAfter != null && DIGITS.matcher(retryAfter.trim()).matches()) {
      delay = parseSeconds(retryAfter.trim());
    } else {
      double backoff = Math.min(BACKOFF_MAX_MS, BACKOFF_BASE_MS * Math.pow(2, attempt - 1));
      double jitter =
          1 - BACKOFF_JITTER + ThreadLocalRandom.current().nextDouble() * 2 * BACKOFF_JITTER;
      delay = Math.round(backoff * jitter);
    }
    sleeper.accept(Math.min(delay, MAX_WAIT_MS));
  }

  private static long parseSeconds(String digits) {
    try {
      return Math.multiplyExact(Long.parseLong(digits), 1000L);
    } catch (ArithmeticException | NumberFormatException e) {
      return MAX_WAIT_MS;
    }
  }

  private static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }
}
