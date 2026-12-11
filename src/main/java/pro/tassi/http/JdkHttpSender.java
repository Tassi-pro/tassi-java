package pro.tassi.http;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import pro.tassi.exception.NetworkException;

/** Default sender, based on the JDK's {@link HttpClient}. Redirects are never followed. */
public final class JdkHttpSender implements HttpSender {
  private final HttpClient client;

  public JdkHttpSender(Duration connectTimeout) {
    this.client =
        HttpClient.newBuilder()
            .connectTimeout(connectTimeout)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
  }

  @Override
  public HttpResult send(
      String method, URI uri, Map<String, String> headers, String body, Duration timeout)
      throws IOException {
    HttpRequest.Builder builder = HttpRequest.newBuilder(uri).timeout(timeout);
    headers.forEach(builder::header);
    builder.method(
        method,
        body == null
            ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(body));

    try {
      HttpResponse<String> response =
          client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
      Map<String, String> received = new HashMap<>();
      for (Map.Entry<String, List<String>> header : response.headers().map().entrySet()) {
        if (!header.getValue().isEmpty()) {
          received.put(header.getKey(), header.getValue().get(0));
        }
      }
      return new HttpResult(response.statusCode(), response.body(), received);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new NetworkException("Interrupted while waiting for the Tassi API.", e);
    }
  }
}
