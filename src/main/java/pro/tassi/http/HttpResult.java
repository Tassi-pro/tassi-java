package pro.tassi.http;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Raw answer of the HTTP layer. */
public final class HttpResult {
  private final int status;
  private final String body;
  private final Map<String, String> headers;

  /**
   * @param headers header values by name; names are matched case-insensitively.
   */
  public HttpResult(int status, String body, Map<String, String> headers) {
    this.status = status;
    this.body = body != null ? body : "";
    Map<String, String> lower = new HashMap<>();
    for (Map.Entry<String, String> header : headers.entrySet()) {
      lower.put(header.getKey().toLowerCase(Locale.ROOT), header.getValue());
    }
    this.headers = Collections.unmodifiableMap(lower);
  }

  public HttpResult(int status, String body) {
    this(status, body, Collections.emptyMap());
  }

  public int status() {
    return status;
  }

  public String body() {
    return body;
  }

  /** The value of a header, or null. */
  public String header(String name) {
    return headers.get(name.toLowerCase(Locale.ROOT));
  }
}
