package com.tassi;

import com.google.gson.JsonArray;
import com.tassi.exception.ApiConnectionException;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.*;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ShipmentTest {

    private MockWebServer mockServer;

    @BeforeEach
    void setUp() throws IOException {
        mockServer = new MockWebServer();
        mockServer.start();

        Tassi.setApiKey("test_api_key");
        Tassi.setEnvironment("sandbox");
        Tassi.setApiBase(mockServer.url("/").toString().replaceAll("/$", ""));
    }

    @AfterEach
    void tearDown() throws IOException {
        mockServer.shutdown();
        Tassi.setApiBase(null);
    }

    @Test
    void testCreate() throws ApiConnectionException {
        String mockResponse = "{"
            + "\"delivery_options\": ["
            + "  {"
            + "    \"id\": 17,"
            + "    \"option_type\": \"economy\","
            + "    \"estimated_days\": 1,"
            + "    \"cost\": \"14.0\","
            + "    \"strategy\": \"cheapest\","
            + "    \"route\": {"
            + "      \"id\": 17,"
            + "      \"origin\": \"Cotonou\","
            + "      \"destination\": \"Porto-Novo\","
            + "      \"total_cost\": \"14.0\","
            + "      \"status\": \"planned\""
            + "    }"
            + "  },"
            + "  {"
            + "    \"id\": 16,"
            + "    \"option_type\": \"express\","
            + "    \"estimated_days\": 1,"
            + "    \"cost\": \"14.0\","
            + "    \"strategy\": \"fastest\","
            + "    \"route\": {"
            + "      \"id\": 16,"
            + "      \"origin\": \"Cotonou\","
            + "      \"destination\": \"Porto-Novo\""
            + "    }"
            + "  }"
            + "]"
            + "}";

        mockServer.enqueue(new MockResponse()
                .setBody(mockResponse)
                .setHeader("Content-Type", "application/json"));

        Map<String, Object> customer = new HashMap<>();
        customer.put("first_name", "John");
        customer.put("last_name", "Doe");
        customer.put("email", "john@example.com");
        customer.put("address", "123 Main St");
        customer.put("city", "Cotonou");
        customer.put("country_code", "BJ");

        Map<String, Object> pkg = new HashMap<>();
        pkg.put("description", "Test package");
        pkg.put("weight", 5);
        pkg.put("dimensions", "10x10x10");
        pkg.put("declared_value", "100");
        pkg.put("currency", "USD");
        pkg.put("insurance", false);

        Map<String, Object> params = new HashMap<>();
        params.put("marketplace_id", "1");
        params.put("customer", customer);
        params.put("pickup_point_id", 4);
        params.put("package", pkg);

        TassiObject result = Shipment.create(params);

        assertNotNull(result);
        JsonArray options = result.get("delivery_options").getAsJsonArray();
        assertNotNull(options);
        assertEquals(2, options.size());
        assertEquals("economy", options.get(0).getAsJsonObject().get("option_type").getAsString());
        assertEquals("14.0", options.get(0).getAsJsonObject().get("cost").getAsString());
        assertEquals(17, options.get(0).getAsJsonObject().get("route").getAsJsonObject().get("id").getAsInt());
    }

    @Test
    void testCreateValidationError() {
        String errorResponse = "{\"error\": \"Missing required fields\"}";

        mockServer.enqueue(new MockResponse()
                .setResponseCode(400)
                .setBody(errorResponse)
                .setHeader("Content-Type", "application/json"));

        Map<String, Object> params = new HashMap<>();
        params.put("marketplace_id", "1");

        assertThrows(ApiConnectionException.class, () -> {
            Shipment.create(params);
        });
    }

    @Test
    void testConfirm() throws ApiConnectionException {
        String mockResponse = "{"
            + "\"movement\": {"
            + "  \"id\": 26,"
            + "  \"action\": \"debit\","
            + "  \"description\": \"Shipment cost for route ID 17\","
            + "  \"amount\": \"14.0\","
            + "  \"wallet_id\": 7,"
            + "  \"created_at\": \"2025-12-19T15:50:50.413Z\""
            + "},"
            + "\"message\": \"shipment confirmed successfully\""
            + "}";

        mockServer.enqueue(new MockResponse()
                .setBody(mockResponse)
                .setHeader("Content-Type", "application/json"));

        TassiObject result = Shipment.confirm(17);

        assertNotNull(result);
        assertEquals("shipment confirmed successfully", result.getString("message"));
        assertNotNull(result.getObject("movement"));
        assertEquals("debit", result.getObject("movement").get("action").getAsString());
        assertEquals("14.0", result.getObject("movement").get("amount").getAsString());
    }

    @Test
    void testConfirmError() {
        String errorResponse = "{\"error\": \"Route not found\"}";

        mockServer.enqueue(new MockResponse()
                .setResponseCode(404)
                .setBody(errorResponse)
                .setHeader("Content-Type", "application/json"));

        ApiConnectionException exception = assertThrows(ApiConnectionException.class, () -> {
            Shipment.confirm(99999);
        });

        assertEquals(404, exception.getHttpStatus());
    }
}