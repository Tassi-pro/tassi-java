package pro.tassi;

import java.util.List;
import java.util.Map;

/**
 * Optional values of one call, always the last argument. Every method also exists without it.
 *
 * <p>Each method reads only the options that make sense for it (see its Javadoc) and ignores the
 * others.
 *
 * <pre>{@code
 * tassi.shipments().cancel(329, RequestOptions.builder().reason("Order cancelled").build());
 * }</pre>
 */
public final class RequestOptions {
  private static final RequestOptions EMPTY = builder().build();

  private final String idempotencyKey;
  private final String reason;
  private final Boolean international;
  private final String searchQuery;
  private final Integer page;
  private final Integer perPage;
  private final Boolean serviceableOnly;
  private final String type;
  private final List<String> enabledEvents;
  private final String description;
  private final Map<String, Object> queryParams;
  private final Object body;
  private final Boolean retryable;

  private RequestOptions(Builder b) {
    this.idempotencyKey = b.idempotencyKey;
    this.reason = b.reason;
    this.international = b.international;
    this.searchQuery = b.searchQuery;
    this.page = b.page;
    this.perPage = b.perPage;
    this.serviceableOnly = b.serviceableOnly;
    this.type = b.type;
    this.enabledEvents = b.enabledEvents;
    this.description = b.description;
    this.queryParams = b.queryParams;
    this.body = b.body;
    this.retryable = b.retryable;
  }

  public static Builder builder() {
    return new Builder();
  }

  /** No option set. */
  public static RequestOptions empty() {
    return EMPTY;
  }

  /** Idempotency-Key of a write. A random one is generated when absent. */
  public String idempotencyKey() {
    return idempotencyKey;
  }

  /** {@code shipments().cancel}: why the shipment is cancelled. */
  public String reason() {
    return reason;
  }

  /** {@code shipments().create}: true if destination and pickup are in different countries. */
  public boolean international() {
    return Boolean.TRUE.equals(international);
  }

  /** {@code shipments().search}: the search text, sent as {@code q}. */
  public String searchQuery() {
    return searchQuery;
  }

  /** Lists and searches: page number. */
  public Integer page() {
    return page;
  }

  /** {@code shipments().search} and {@code wallet().history}: page size. */
  public Integer perPage() {
    return perPage;
  }

  /** {@code pickupPoints().list}: only the points a carrier currently serves. */
  public boolean serviceableOnly() {
    return Boolean.TRUE.equals(serviceableOnly);
  }

  /** {@code wallet().history}: a {@link WalletMovementType}. */
  public String type() {
    return type;
  }

  /** {@code webhookEndpoints().create}: event types; all events when absent. */
  public List<String> enabledEvents() {
    return enabledEvents;
  }

  /** {@code webhookEndpoints().create}: free-text description. */
  public String description() {
    return description;
  }

  /** {@code TassiClient.request}: query parameters. */
  public Map<String, Object> queryParams() {
    return queryParams;
  }

  /** {@code TassiClient.request}: JSON body (a Map, a List...). */
  public Object body() {
    return body;
  }

  /** {@code TassiClient.request}: force or forbid retries. Default: GET, or a key was given. */
  public Boolean retryable() {
    return retryable;
  }

  /** Builder of {@link RequestOptions}. */
  public static final class Builder {
    private String idempotencyKey;
    private String reason;
    private Boolean international;
    private String searchQuery;
    private Integer page;
    private Integer perPage;
    private Boolean serviceableOnly;
    private String type;
    private List<String> enabledEvents;
    private String description;
    private Map<String, Object> queryParams;
    private Object body;
    private Boolean retryable;

    private Builder() {}

    public Builder idempotencyKey(String idempotencyKey) {
      this.idempotencyKey = idempotencyKey;
      return this;
    }

    public Builder reason(String reason) {
      this.reason = reason;
      return this;
    }

    public Builder international(boolean international) {
      this.international = international;
      return this;
    }

    public Builder searchQuery(String searchQuery) {
      this.searchQuery = searchQuery;
      return this;
    }

    public Builder page(int page) {
      this.page = page;
      return this;
    }

    public Builder perPage(int perPage) {
      this.perPage = perPage;
      return this;
    }

    public Builder serviceableOnly(boolean serviceableOnly) {
      this.serviceableOnly = serviceableOnly;
      return this;
    }

    public Builder type(String type) {
      this.type = type;
      return this;
    }

    public Builder enabledEvents(List<String> enabledEvents) {
      this.enabledEvents = enabledEvents;
      return this;
    }

    public Builder description(String description) {
      this.description = description;
      return this;
    }

    public Builder queryParams(Map<String, Object> queryParams) {
      this.queryParams = queryParams;
      return this;
    }

    public Builder body(Object body) {
      this.body = body;
      return this;
    }

    public Builder retryable(boolean retryable) {
      this.retryable = retryable;
      return this;
    }

    public RequestOptions build() {
      return new RequestOptions(this);
    }
  }
}
