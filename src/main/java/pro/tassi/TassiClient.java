package pro.tassi;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.util.Locale;
import java.util.function.LongConsumer;
import java.util.regex.Pattern;
import pro.tassi.exception.InvalidParametersException;
import pro.tassi.http.HttpSender;
import pro.tassi.http.HttpTransport;
import pro.tassi.http.JdkHttpSender;
import pro.tassi.service.Labels;
import pro.tassi.service.PickupPoints;
import pro.tassi.service.Rates;
import pro.tassi.service.Shipments;
import pro.tassi.service.Tracking;
import pro.tassi.service.Wallet;
import pro.tassi.service.WebhookEndpoints;

/**
 * Entry point. One client per Tassi account, no global state. Server-side only: it holds your
 * secret key.
 *
 * <pre>{@code
 * TassiClient tassi =
 *     TassiClient.builder(System.getenv("TASSI_SECRET_KEY")).environment(Environment.SANDBOX).build();
 * }</pre>
 */
public final class TassiClient {
  /** Only secret keys can call the API. */
  public static final String SECRET_KEY_PREFIX = "tassi_sec_";

  public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);
  public static final int DEFAULT_MAX_RETRIES = 2;

  private static final Pattern KEY_CHARS = Pattern.compile("^[A-Za-z0-9_-]+$");

  private final HttpTransport transport;
  private final Rates rates;
  private final Shipments shipments;
  private final Labels labels;
  private final Tracking tracking;
  private final PickupPoints pickupPoints;
  private final WebhookEndpoints webhookEndpoints;
  private final Wallet wallet;

  private TassiClient(Builder b) {
    String apiKey = b.apiKey == null ? "" : b.apiKey.trim();
    // A key pasted with a line break would end up, in clear, in a header error: never echo it.
    if (!apiKey.startsWith(SECRET_KEY_PREFIX) || !KEY_CHARS.matcher(apiKey).matches()) {
      throw new InvalidParametersException(
          "Invalid API key: only a secret key \"tassi_sec_...\" is accepted.");
    }
    if (b.environment == null) {
      throw new InvalidParametersException("environment must be SANDBOX or PRODUCTION.");
    }

    String baseUrl =
        (b.baseUrl != null ? b.baseUrl : b.environment.baseUrl()).replaceAll("/+$", "");
    // Plain http is only accepted for a local server (tests).
    URI uri;
    try {
      uri = new URI(baseUrl);
    } catch (URISyntaxException e) {
      uri = null;
    }
    String scheme = uri == null ? null : uri.getScheme();
    String host = uri == null ? null : uri.getHost();
    boolean local = "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host);
    if (host == null
        || !("https".equalsIgnoreCase(scheme) || ("http".equalsIgnoreCase(scheme) && local))) {
      throw new InvalidParametersException("baseUrl must be an https URL.");
    }
    if (b.timeout == null || b.timeout.isZero() || b.timeout.isNegative()) {
      throw new InvalidParametersException("timeout must be positive.");
    }
    if (b.maxRetries < 0) {
      throw new InvalidParametersException("maxRetries cannot be negative.");
    }

    String userAgent =
        "tassi-java/" + Version.VALUE + " Java/" + System.getProperty("java.version");
    if (b.userAgentSuffix != null && !b.userAgentSuffix.trim().isEmpty()) {
      userAgent += " " + b.userAgentSuffix.trim();
    }

    this.transport =
        new HttpTransport(
            apiKey,
            baseUrl,
            b.sender != null ? b.sender : new JdkHttpSender(b.timeout),
            userAgent,
            b.timeout,
            b.maxRetries,
            b.sleeper != null ? b.sleeper : TassiClient::sleep);

    this.rates = new Rates(transport);
    this.shipments = new Shipments(transport);
    this.labels = new Labels(transport);
    this.tracking = new Tracking(transport);
    this.pickupPoints = new PickupPoints(transport);
    this.webhookEndpoints = new WebhookEndpoints(transport);
    this.wallet = new Wallet(transport);
  }

  /** Starts a client for a secret key (tassi_sec_...). Read it from the environment. */
  public static Builder builder(String apiKey) {
    return new Builder(apiKey);
  }

  public Rates rates() {
    return rates;
  }

  public Shipments shipments() {
    return shipments;
  }

  public Labels labels() {
    return labels;
  }

  public Tracking tracking() {
    return tracking;
  }

  public PickupPoints pickupPoints() {
    return pickupPoints;
  }

  public WebhookEndpoints webhookEndpoints() {
    return webhookEndpoints;
  }

  public Wallet wallet() {
    return wallet;
  }

  /** Direct call to an operation the library does not expose yet. */
  public JsonNode request(String method, String path) {
    return request(method, path, RequestOptions.empty());
  }

  /**
   * Direct call to an operation the library does not expose yet. Reads {@code queryParams}, {@code
   * body}, {@code idempotencyKey} and {@code retryable} from the options. No key is generated.
   */
  public JsonNode request(String method, String path, RequestOptions options) {
    String key =
        options.idempotencyKey() != null ? IdempotencyKey.check(options.idempotencyKey()) : null;
    return transport
        .call(method.toUpperCase(Locale.ROOT), "/" + path.replaceAll("^/+", ""))
        .query(options.queryParams())
        .body(options.body())
        .idempotencyKey(key)
        .retryable(options.retryable())
        .send();
  }

  private static void sleep(long millis) {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  /** Builder of {@link TassiClient}. Defaults: sandbox, 10 s timeout, 2 retries. */
  public static final class Builder {
    private final String apiKey;
    private Environment environment = Environment.SANDBOX;
    private Duration timeout = DEFAULT_TIMEOUT;
    private int maxRetries = DEFAULT_MAX_RETRIES;
    private String userAgentSuffix;
    private String baseUrl;
    private HttpSender sender;
    private LongConsumer sleeper;

    private Builder(String apiKey) {
      this.apiKey = apiKey;
    }

    /** SANDBOX (default) or PRODUCTION. */
    public Builder environment(Environment environment) {
      this.environment = environment;
      return this;
    }

    /** Timeout per request (10 s by default). */
    public Builder timeout(Duration timeout) {
      this.timeout = timeout;
      return this;
    }

    /**
     * Retries on network errors, 429 and 5xx (2 by default). POST writes are retried only with an
     * idempotency key (PUT, PATCH, DELETE and rates are retried without one).
     */
    public Builder maxRetries(int maxRetries) {
      this.maxRetries = maxRetries;
      return this;
    }

    /** Appended to the User-Agent, e.g. "my-plugin/1.2.0". */
    public Builder userAgentSuffix(String userAgentSuffix) {
      this.userAgentSuffix = userAgentSuffix;
      return this;
    }

    /**
     * Internal, for Tassi staging and tests only: overrides the API URL. Integrators choose an
     * {@link Environment} instead.
     */
    public Builder baseUrl(String baseUrl) {
      this.baseUrl = baseUrl;
      return this;
    }

    /** Internal (tests): replaces the HTTP layer. */
    Builder sender(HttpSender sender) {
      this.sender = sender;
      return this;
    }

    /** Internal (tests): replaces the wait between two attempts, in milliseconds. */
    Builder sleeper(LongConsumer sleeper) {
      this.sleeper = sleeper;
      return this;
    }

    public TassiClient build() {
      return new TassiClient(this);
    }
  }
}
