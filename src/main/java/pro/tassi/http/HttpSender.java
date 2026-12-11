package pro.tassi.http;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.Map;

/**
 * Sends one HTTP request. Internal: the default implementation uses {@code java.net.http}, tests
 * replace it.
 */
public interface HttpSender {
  /**
   * @param body request body, or null
   * @return the answer, whatever its status
   * @throws IOException on any transport failure (timeout, DNS, connection reset...)
   */
  HttpResult send(
      String method, URI uri, Map<String, String> headers, String body, Duration timeout)
      throws IOException;
}
