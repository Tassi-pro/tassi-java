package pro.tassi;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import pro.tassi.http.HttpResult;
import pro.tassi.http.Json;

/** Builds a client on a fake HTTP layer, with a sleeper that records the waits. */
final class TestSupport {
  static final String KEY = "tassi_sec_mkp_test";

  private TestSupport() {}

  static final class Fixture {
    final TassiClient client;
    final FakeSender sender;
    final List<Long> sleeps;

    Fixture(TassiClient client, FakeSender sender, List<Long> sleeps) {
      this.client = client;
      this.sender = sender;
      this.sleeps = sleeps;
    }
  }

  static Fixture fixture(Object... prepared) {
    return fixture(builder -> {}, prepared);
  }

  static Fixture fixture(Consumer<TassiClient.Builder> customize, Object... prepared) {
    FakeSender sender = new FakeSender(prepared);
    List<Long> sleeps = new ArrayList<>();
    TassiClient.Builder builder = TassiClient.builder(KEY).sender(sender).sleeper(sleeps::add);
    customize.accept(builder);
    return new Fixture(builder.build(), sender, sleeps);
  }

  static HttpResult json(int status, String body) {
    return new HttpResult(status, body, Collections.emptyMap());
  }

  static HttpResult json(int status, String body, String headerName, String headerValue) {
    return new HttpResult(status, body, Collections.singletonMap(headerName, headerValue));
  }

  static IOException networkFailure() {
    return new IOException("connection reset");
  }

  static JsonNode parse(String json) {
    try {
      return Json.MAPPER.readTree(json);
    } catch (IOException e) {
      throw new IllegalArgumentException(e);
    }
  }

  static Map<String, Object> map(Object... pairs) {
    Map<String, Object> map = new LinkedHashMap<>();
    for (int i = 0; i < pairs.length; i += 2) {
      map.put((String) pairs[i], pairs[i + 1]);
    }
    return map;
  }

  static List<Object> list(Object... items) {
    List<Object> list = new ArrayList<>();
    Collections.addAll(list, items);
    return list;
  }

  /** A valid shipment, like the one in the tassi-js tests. */
  static Map<String, Object> shipment() {
    return map(
        "pickup_point_id", 109,
        "customer",
            map(
                "firstname", "Awa",
                "lastname", "Diallo",
                "email", "awa@example.com",
                "phone_prefix", "+229",
                "phone_number", "97000000",
                "address", "Carrefour Banikanni",
                "city", "Parakou",
                "country_code", "BJ"),
        "package",
            map(
                "weight",
                1.2,
                "currency",
                "EUR",
                "items",
                list(map("description", "Fabric", "quantity", 2, "unit_value", 15))));
  }
}
