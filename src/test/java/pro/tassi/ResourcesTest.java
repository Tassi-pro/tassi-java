package pro.tassi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pro.tassi.TestSupport.fixture;
import static pro.tassi.TestSupport.json;
import static pro.tassi.TestSupport.list;
import static pro.tassi.TestSupport.map;
import static pro.tassi.TestSupport.networkFailure;
import static pro.tassi.TestSupport.parse;
import static pro.tassi.TestSupport.shipment;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pro.tassi.TestSupport.Fixture;
import pro.tassi.exception.InvalidParametersException;
import pro.tassi.service.Rates;
import pro.tassi.service.Shipments;
import pro.tassi.service.WebhookEndpoints;

class ResourcesTest {
  private static final String BASE = "https://sandbox-api.tassi.pro";
  private static final String CREATED = "{\"shipment\":{\"id\":1},\"delivery_options\":[]}";

  private static List<String> problems(Runnable call) {
    return assertThrows(InvalidParametersException.class, call::run).getProblems();
  }

  private static RequestOptions key(String key) {
    return RequestOptions.builder().idempotencyKey(key).build();
  }

  // ---- shipments ----

  @Test
  void keepsTheSameIdempotencyKeyOnEveryAttempt() {
    Fixture f = fixture(networkFailure(), json(503, "{}"), json(201, CREATED));

    f.client.shipments().create(shipment());

    List<String> keys = new java.util.ArrayList<>();
    f.sender.calls.forEach(c -> keys.add(c.header("Idempotency-Key")));
    assertEquals(3, keys.size());
    assertNotNull(keys.get(0));
    assertEquals(1, new HashSet<>(keys).size());
  }

  @Test
  void sendsTheGivenIdempotencyKey() {
    Fixture f = fixture(json(201, CREATED));

    f.client.shipments().create(shipment(), key("order-1001-create"));

    assertEquals("order-1001-create", f.sender.calls.get(0).header("Idempotency-Key"));
  }

  @Test
  void acceptsNumericStringsForWeightAndUnitValue() {
    Fixture f = fixture(json(200, CREATED));
    Map<String, Object> params = shipment();
    Map<String, Object> pack = (Map<String, Object>) params.get("package");
    pack.put("weight", "1.2");
    ((Map<String, Object>) ((List<Object>) pack.get("items")).get(0)).put("unit_value", "15.50");

    f.client.shipments().create(params);

    assertEquals(1, f.sender.calls.size());
  }

  @ParameterizedTest
  @ValueSource(strings = {"NaN", "Infinity", "-Infinity", "abc", ""})
  void rejectsNonFiniteOrNonNumericWeightAndUnitValue(String bad) {
    Fixture f = fixture();
    Map<String, Object> params = shipment();
    Map<String, Object> pack = (Map<String, Object>) params.get("package");
    pack.put("weight", bad);
    ((Map<String, Object>) ((List<Object>) pack.get("items")).get(0)).put("unit_value", bad);

    assertEquals(
        Arrays.asList(
            "The package weight must be greater than 0 kg.", "Item 1: unit value is required."),
        problems(() -> f.client.shipments().create(params)));
    assertEquals(0, f.sender.calls.size());
  }

  @Test
  void ratesRejectANonFiniteWeight() {
    Fixture f = fixture();

    assertTrue(
        problems(
                () ->
                    f.client
                        .rates()
                        .get(
                            map(
                                "pickup_point_id", 109,
                                "destination", map("country_code", "BJ"),
                                "package", map("weight", Double.NaN))))
            .contains("The package weight must be greater than 0 kg."));
  }

  @Test
  void requiresAtLeastOneItemWithoutANetworkCall() {
    Fixture f = fixture();
    Map<String, Object> params = shipment();
    ((Map<String, Object>) params.get("package")).put("items", list());

    assertTrue(
        problems(() -> f.client.shipments().create(params))
            .contains("The package must contain at least one item."));
    assertEquals(0, f.sender.calls.size());
  }

  @Test
  void requiresTheAddressEvenWithCoordinates() {
    Fixture f = fixture();
    Map<String, Object> params = shipment();
    Map<String, Object> customer = (Map<String, Object>) params.get("customer");
    customer.put("address", "");
    customer.put("latitude", 9.35);
    customer.put("longitude", 2.63);

    assertTrue(
        problems(() -> f.client.shipments().create(params))
            .contains("Customer: address is required, even with GPS coordinates."));
  }

  @Test
  void requiresAnHsCodeForInternationalShipments() {
    Fixture f = fixture();

    List<String> list =
        problems(
            () ->
                f.client
                    .shipments()
                    .create(shipment(), RequestOptions.builder().international(true).build()));

    assertEquals(Arrays.asList("Item 1: HS code is required for an international shipment."), list);
  }

  @Test
  void rejectsACurrencyOtherThanTheEuro() {
    Fixture f = fixture();
    Map<String, Object> params = shipment();
    ((Map<String, Object>) params.get("package")).put("currency", "XOF");

    assertEquals(
        Arrays.asList("Only the euro (EUR) is accepted."),
        problems(() -> f.client.shipments().create(params)));
  }

  @Test
  void reportsEveryProblemAtOnce() {
    Fixture f = fixture();

    List<String> list = problems(() -> f.client.shipments().create(map()));

    assertEquals(
        Arrays.asList(
            "The pickup point is required.",
            "The customer is required.",
            "The package is required."),
        list);
  }

  @Test
  void acceptsAnExistingCustomerId() {
    Fixture f = fixture(json(201, CREATED));
    Map<String, Object> params = shipment();
    params.remove("customer");
    params.put("customer_id", 7);

    f.client.shipments().create(params);

    assertEquals(1, f.sender.calls.size());
  }

  @Test
  void confirmsTheChosenRoute() {
    Fixture f = fixture(json(200, "{\"package\":{}}"));

    f.client.shipments().confirm(611, key("order-1001-confirm"));

    assertEquals(BASE + "/shipments/confirm", f.sender.calls.get(0).url());
    assertEquals(parse("{\"route_id\":611}"), parse(f.sender.calls.get(0).body));
  }

  @Test
  void cancelsWithoutABodyWhenNoReasonIsGiven() {
    Fixture f = fixture(json(200, "{\"message\":\"ok\"}"));

    f.client.shipments().cancel(329);

    assertEquals(BASE + "/shipments/329/cancel", f.sender.calls.get(0).url());
    assertNull(f.sender.calls.get(0).body);
    assertNotNull(f.sender.calls.get(0).header("Idempotency-Key"));
  }

  @Test
  void cancelsWithAReason() {
    Fixture f = fixture(json(200, "{\"message\":\"ok\"}"));

    f.client.shipments().cancel(329, RequestOptions.builder().reason("Order cancelled").build());

    assertEquals(parse("{\"reason\":\"Order cancelled\"}"), parse(f.sender.calls.get(0).body));
  }

  @Test
  void searchesWithSnakeCaseQueryParameters() {
    Fixture f = fixture(json(200, "{\"data\":[],\"pagination\":{}}"));

    f.client
        .shipments()
        .search(RequestOptions.builder().searchQuery("TRK").page(2).perPage(50).build());

    assertEquals(BASE + "/shipments/search?q=TRK&page=2&per_page=50", f.sender.calls.get(0).url());
  }

  @Test
  void getsAPackage() {
    Fixture f = fixture(json(200, "{\"package\":{\"id\":22}}"));

    assertEquals(22, f.client.shipments().get(22).get("package").get("id").asInt());
    assertEquals(BASE + "/packages/22", f.sender.calls.get(0).url());
  }

  @Test
  void rejectsAnInvalidIdWithoutANetworkCall() {
    Fixture f = fixture();

    assertThrows(InvalidParametersException.class, () -> f.client.shipments().get(0));
    assertEquals(0, f.sender.calls.size());
  }

  @Test
  void rejectsAMissingPickupPointWithoutANetworkCall() {
    Fixture f = fixture();

    assertThrows(InvalidParametersException.class, () -> f.client.pickupPoints().create(null));
    assertThrows(InvalidParametersException.class, () -> f.client.pickupPoints().update(1, null));
    assertEquals(0, f.sender.calls.size());
  }

  @Test
  void thePriceToChargeIsTotalPriceNotCost() {
    JsonNode rates =
        parse(
            "{\"rates\":[{\"option_type\":\"economy\",\"total_price\":\"11.35\",\"carrier_cost\":\"11.13\"}],"
                + "\"international\":false}");
    JsonNode created =
        parse(
            "{\"shipment\":{\"id\":1},\"delivery_options\":[{\"option_type\":\"economy\",\"cost\":\"11.13\",\"route\":{\"id\":611}}]}");

    assertEquals("11.35", Rates.find(rates, OptionType.ECONOMY).get("total_price").asText());
    assertEquals(
        611, Shipments.findOption(created, OptionType.ECONOMY).get("route").get("id").asInt());
    assertNull(Shipments.findOption(created, OptionType.EXPRESS));
  }

  // ---- rates ----

  @Test
  void ratesAreRetriedWithoutAKeyBecauseTheyCreateNothing() {
    Fixture f = fixture(json(503, "{}"), json(200, "{\"rates\":[]}"));

    f.client
        .rates()
        .get(
            map(
                "pickup_point_id",
                109,
                "destination",
                map("country_code", "BJ"),
                "package",
                map("weight", 1)));

    assertEquals(2, f.sender.calls.size());
    assertNull(f.sender.calls.get(0).header("Idempotency-Key"));
  }

  @Test
  void ratesRequireThePickupPointDestinationAndWeight() {
    Fixture f = fixture();

    List<String> list = problems(() -> f.client.rates().get(map("package", map("weight", 0))));

    assertEquals(
        Arrays.asList(
            "The pickup point is required.",
            "The destination country is required.",
            "The package weight must be greater than 0 kg."),
        list);
  }

  // ---- labels ----

  @Test
  void returnsTheLatestPrintableLabel() {
    Fixture f =
        fixture(
            json(
                200,
                "{\"shipping_labels\":[{\"id\":3,\"status\":\"failed\"},"
                    + "{\"id\":2,\"status\":\"generated\",\"download_url\":\"https://x/2.pdf\"}]}"));

    assertEquals(2, f.client.labels().latest(22).get("id").asInt());
    assertEquals(BASE + "/packages/22/shipping_labels", f.sender.calls.get(0).url());
  }

  @Test
  void returnsNullWhenNoLabelIsPrintable() {
    Fixture f = fixture(json(200, "{\"shipping_labels\":[{\"id\":3,\"status\":\"expired\"}]}"));

    assertNull(f.client.labels().latest(22));
  }

  @Test
  void getsALabel() {
    Fixture f = fixture(json(200, "{\"shipping_label\":{\"id\":2}}"));

    f.client.labels().get(22, 2);

    assertEquals(BASE + "/packages/22/shipping_labels/2", f.sender.calls.get(0).url());
  }

  // ---- tracking ----

  @Test
  void trackingIsPublicNoKeyIsSent() {
    Fixture f = fixture(json(200, "{\"shipment\":{}}"));

    f.client.tracking().get("TRK_D28A6BEF46281A67");

    assertNull(f.sender.calls.get(0).header("Authorization"));
    assertEquals(BASE + "/tracking/TRK_D28A6BEF46281A67", f.sender.calls.get(0).url());
  }

  @Test
  void trackingEncodesTheNumber() {
    Fixture f = fixture(json(200, "{}"));

    f.client.tracking().get("a b/c");

    assertEquals(BASE + "/tracking/a%20b%2Fc", f.sender.calls.get(0).url());
  }

  @Test
  void rejectsAnEmptyTrackingNumber() {
    Fixture f = fixture();

    assertThrows(InvalidParametersException.class, () -> f.client.tracking().get("  "));
  }

  // ---- pickup points ----

  @Test
  void listsOnlyTheServiceablePoints() {
    Fixture f = fixture(json(200, "{\"pickup_points\":[]}"));

    f.client.pickupPoints().list(RequestOptions.builder().serviceableOnly(true).build());

    assertEquals(
        BASE + "/marketplace_module/pickup_points?serviceable=1", f.sender.calls.get(0).url());
  }

  @Test
  void wrapsTheFieldsInPickupPoint() {
    Fixture f = fixture(json(201, "{\"pickup_point\":{\"id\":1}}"));

    f.client.pickupPoints().create(map("name", "Store", "city", "Cotonou"));

    FakeSender.Call call = f.sender.calls.get(0);
    assertEquals(
        parse("{\"pickup_point\":{\"name\":\"Store\",\"city\":\"Cotonou\"}}"), parse(call.body));
    assertNotNull(call.header("Idempotency-Key"));
  }

  @Test
  void updatesWithAPutThatIsRetried() {
    Fixture f = fixture(json(503, "{}"), json(200, "{\"pickup_point\":{}}"));

    f.client.pickupPoints().update(4, map("name", "New"));

    assertEquals("PUT", f.sender.calls.get(0).method);
    assertEquals(2, f.sender.calls.size());
    assertNull(f.sender.calls.get(0).header("Idempotency-Key"));
  }

  // ---- webhook endpoints ----

  @Test
  void subscribesToEveryEventByDefault() {
    Fixture f = fixture(json(201, "{\"webhook_endpoint\":{\"id\":1,\"secret\":\"whsec_x\"}}"));

    f.client.webhookEndpoints().create("https://shop.example/webhooks/tassi");

    assertEquals(
        parse("{\"url\":\"https://shop.example/webhooks/tassi\",\"enabled_events\":[\"*\"]}"),
        parse(f.sender.calls.get(0).body));
    assertEquals(Arrays.asList("*"), WebhookEndpoints.ALL_EVENTS);
  }

  @Test
  void createsWithEventsAndADescription() {
    Fixture f = fixture(json(201, "{\"webhook_endpoint\":{}}"));

    f.client
        .webhookEndpoints()
        .create(
            "https://shop.example/hook",
            RequestOptions.builder()
                .enabledEvents(Arrays.asList("package.delivered"))
                .description("Shop")
                .build());

    assertEquals(
        parse(
            "{\"url\":\"https://shop.example/hook\",\"enabled_events\":[\"package.delivered\"],\"description\":\"Shop\"}"),
        parse(f.sender.calls.get(0).body));
  }

  @Test
  void rejectsANonHttpsWebhookUrl() {
    Fixture f = fixture();

    assertThrows(
        InvalidParametersException.class,
        () -> f.client.webhookEndpoints().create("http://shop.example/hook"));
  }

  @Test
  void reEnablesAnEndpoint() {
    Fixture f = fixture(json(200, "{\"webhook_endpoint\":{\"id\":4}}"));

    f.client.webhookEndpoints().enable(4);

    assertEquals("PATCH", f.sender.calls.get(0).method);
    assertEquals(parse("{\"status\":\"enabled\"}"), parse(f.sender.calls.get(0).body));
  }

  @Test
  void rollsTheSecretWithAKeyAndTestsWithoutRetries() {
    Fixture f = fixture(json(200, "{\"webhook_endpoint\":{}}"), json(500, "{}"));

    f.client.webhookEndpoints().rollSecret(4);
    assertEquals(BASE + "/webhook_endpoints/4/roll_secret", f.sender.calls.get(0).url());
    assertNotNull(f.sender.calls.get(0).header("Idempotency-Key"));

    assertThrows(RuntimeException.class, () -> f.client.webhookEndpoints().test(4));
    assertEquals(2, f.sender.calls.size());
  }

  // ---- wallet ----

  @Test
  void convertsWalletAmountsToStrings() {
    // Raw body, exactly as the sandbox returned it.
    String raw =
        "{\"wallet\":{\"balance\":1000.0,\"held_amount\":11.35,\"available_balance\":988.65,\"currency\":\"EUR\"}}";
    Fixture f = fixture(json(200, raw));

    JsonNode wallet = f.client.wallet().get().get("wallet");

    assertEquals("1000.00", wallet.get("balance").asText());
    assertTrue(wallet.get("balance").isTextual());
    assertEquals("11.35", wallet.get("held_amount").asText());
    assertEquals("988.65", wallet.get("available_balance").asText());
    assertEquals("EUR", wallet.get("currency").asText());
    assertEquals(BASE + "/marketplace_module/wallet", f.sender.calls.get(0).url());
  }

  @Test
  void filtersTheHistoryByMovementType() {
    Fixture f = fixture(json(200, "{\"wallet_movements\":[],\"meta\":{}}"));

    f.client
        .wallet()
        .history(RequestOptions.builder().type(WalletMovementType.DEBIT).perPage(20).build());

    assertEquals(
        BASE + "/marketplace_module/wallet/history?type=debit&per_page=20",
        f.sender.calls.get(0).url());
  }

  @Test
  void rejectsAnUnknownMovementType() {
    Fixture f = fixture();

    assertThrows(
        InvalidParametersException.class,
        () -> f.client.wallet().history(RequestOptions.builder().type("refund").build()));
  }

  // ---- constants ----

  @Test
  void exposesTheApiConstants() {
    assertEquals("EUR", Currency.EUR);
    assertEquals(Arrays.asList("express", "standard", "economy"), OptionType.ALL);
    assertTrue(PackageStatus.FINAL.contains(PackageStatus.DELIVERED));
    assertEquals(Arrays.asList("generated", "printed"), LabelStatus.PRINTABLE);
  }
}
