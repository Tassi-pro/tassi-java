package pro.tassi;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import pro.tassi.http.HttpResult;
import pro.tassi.http.HttpSender;

/** Returns prepared answers (an {@link HttpResult} or an {@link IOException}) and records calls. */
final class FakeSender implements HttpSender {
  static final class Call {
    final String method;
    final URI uri;
    final Map<String, String> headers;
    final String body;

    Call(String method, URI uri, Map<String, String> headers, String body) {
      this.method = method;
      this.uri = uri;
      this.headers = headers;
      this.body = body;
    }

    String url() {
      return uri.toString();
    }

    String header(String name) {
      return headers.get(name);
    }
  }

  final List<Call> calls = new ArrayList<>();
  private final Queue<Object> queue = new ArrayDeque<>();

  FakeSender(Object... prepared) {
    for (Object item : prepared) {
      queue.add(item);
    }
  }

  @Override
  public HttpResult send(
      String method, URI uri, Map<String, String> headers, String body, Duration timeout)
      throws IOException {
    calls.add(new Call(method, uri, headers, body));
    Object next = queue.poll();
    if (next == null) {
      throw new IllegalStateException("No response prepared");
    }
    if (next instanceof IOException) {
      throw (IOException) next;
    }
    return (HttpResult) next;
  }
}
