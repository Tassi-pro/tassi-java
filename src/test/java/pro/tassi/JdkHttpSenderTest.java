package pro.tassi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pro.tassi.TestSupport.map;

import com.fasterxml.jackson.databind.JsonNode;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pro.tassi.exception.NetworkException;
import pro.tassi.exception.UnprocessableEntityException;

/** The real JDK HTTP layer against a local server: no network to Tassi. */
class JdkHttpSenderTest {
  private HttpServer server;
  private final AtomicReference<String> lastBody = new AtomicReference<>();
  private final AtomicReference<String> lastAuth = new AtomicReference<>();
  private final AtomicReference<String> lastAgent = new AtomicReference<>();
  private final AtomicInteger hits = new AtomicInteger();

  @BeforeEach
  void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.createContext(
        "/",
        exchange -> {
          hits.incrementAndGet();
          lastBody.set(
              new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
          lastAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
          lastAgent.set(exchange.getRequestHeaders().getFirst("User-Agent"));
          String path = exchange.getRequestURI().getPath();
          int status = path.equals("/boom") ? 422 : 200;
          String answer =
              status == 422
                  ? "{\"message\":\"Insufficient funds\"}"
                  : "{\"path\":\"" + path + "\"}";
          byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
          exchange.getResponseHeaders().add("Content-Type", "application/json");
          exchange.sendResponseHeaders(status, bytes.length);
          exchange.getResponseBody().write(bytes);
          exchange.close();
        });
    server.start();
  }

  @AfterEach
  void stop() {
    server.stop(0);
  }

  private TassiClient client() {
    return TassiClient.builder(TestSupport.KEY)
        .baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
        .maxRetries(0)
        .build();
  }

  @Test
  void sendsARealRequestAndReadsTheJson() {
    JsonNode result =
        client().request("POST", "/ping", RequestOptions.builder().body(map("a", "é")).build());

    assertEquals("/ping", result.get("path").asText());
    assertEquals("{\"a\":\"é\"}", lastBody.get());
    assertEquals("Bearer " + TestSupport.KEY, lastAuth.get());
    assertTrue(lastAgent.get().startsWith("tassi-java/"));
  }

  @Test
  void mapsAnErrorStatus() {
    UnprocessableEntityException e =
        org.junit.jupiter.api.Assertions.assertThrows(
            UnprocessableEntityException.class, () -> client().request("GET", "/boom"));

    assertEquals("Insufficient funds", e.getMessage());
  }

  @Test
  void turnsAnUnreachableServerIntoANetworkException() {
    int port = server.getAddress().getPort();
    server.stop(0);
    TassiClient closed =
        TassiClient.builder(TestSupport.KEY)
            .baseUrl("http://127.0.0.1:" + port)
            .timeout(Duration.ofSeconds(2))
            .maxRetries(0)
            .build();

    assertThrows(NetworkException.class, () -> closed.request("GET", "/ping"));
  }
}
