package com.tassi;

import com.google.gson.JsonArray;
import com.tassi.exception.ApiConnectionException;
import com.tassi.exception.InvalidRequestException;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.*;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MarketplaceTest {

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
    void testRetrieve() throws ApiConnectionException, InvalidRequestException {
        String mockResponse = "{"
            + "\"id\": 1,"
            + "\"name\": \"Market1\","
            + "\"api_name\": \"market1\","
            + "\"website\": \"market1.com\","
            + "\"is_active\": true,"
            + "\"api_configuration\": {},"
            + "\"country_code\": \"BJ\","
            + "\"phone_number\": \"0162000000\","
            + "\"email\": \"abc@gmail.com\","
            + "\"customers_count\": 0,"
            + "\"packages_count\": 4"
            + "}";

        mockServer.enqueue(new MockResponse()
                .setBody(mockResponse)
                .setHeader("Content-Type", "application/json"));

        TassiObject marketplace = Marketplace.retrieve(1);

        assertNotNull(marketplace);
        assertEquals(1L, marketplace.getId());
        assertEquals("Market1", marketplace.getString("name"));
        assertEquals("market1", marketplace.getString("api_name"));
        assertTrue(marketplace.getBoolean("is_active"));
        assertEquals("BJ", marketplace.getString("country_code"));
        assertEquals(4, marketplace.getInt("packages_count"));
    }

    @Test
    void testUpdate() throws ApiConnectionException, InvalidRequestException {
        String mockResponse = "{"
            + "\"id\": 1,"
            + "\"name\": \"Market1\","
            + "\"api_name\": \"market1\","
            + "\"website\": \"market-app.com\","
            + "\"is_active\": true,"
            + "\"api_configuration\": {},"
            + "\"country_code\": \"BJ\","
            + "\"phone_number\": \"0162000000\","
            + "\"email\": \"abc@gmail.com\","
            + "\"customers_count\": 0,"
            + "\"packages_count\": 4"
            + "}";

        mockServer.enqueue(new MockResponse()
                .setBody(mockResponse)
                .setHeader("Content-Type", "application/json"));

        Map<String, Object> params = new HashMap<>();
        params.put("website", "market-app.com");

        TassiObject marketplace = Marketplace.update(1, params);

        assertNotNull(marketplace);
        assertEquals("market-app.com", marketplace.getString("website"));
    }

    @Test
    void testUpdateValidationError() {
        String errorResponse = "{\"error\": \"Invalid email format\"}";

        mockServer.enqueue(new MockResponse()
                .setResponseCode(400)
                .setBody(errorResponse)
                .setHeader("Content-Type", "application/json"));

        Map<String, Object> params = new HashMap<>();
        params.put("email", "invalid-email");

        assertThrows(ApiConnectionException.class, () -> {
            Marketplace.update(1, params);
        });
    }

    @Test
    void testGetWalletHistory() throws ApiConnectionException, InvalidRequestException {
        String mockResponse = "{"
            + "\"wallet_movements\": ["
            + "  {"
            + "    \"id\": 7,"
            + "    \"action\": \"Credit\","
            + "    \"description\": \"Test credit\","
            + "    \"amount\": \"1.0\","
            + "    \"created_at\": \"2025-09-27T12:43:59Z\","
            + "    \"wallet_id\": 1"
            + "  },"
            + "  {"
            + "    \"id\": 6,"
            + "    \"action\": \"Credit\","
            + "    \"description\": \"Test credit\","
            + "    \"amount\": \"1.0\","
            + "    \"created_at\": \"2025-09-27T12:43:57Z\","
            + "    \"wallet_id\": 1"
            + "  },"
            + "  {"
            + "    \"id\": 5,"
            + "    \"action\": \"Debit\","
            + "    \"description\": \"Test debit\","
            + "    \"amount\": \"1.0\","
            + "    \"created_at\": \"2025-09-27T12:43:46Z\","
            + "    \"wallet_id\": 1"
            + "  }"
            + "]"
            + "}";

        mockServer.enqueue(new MockResponse()
                .setBody(mockResponse)
                .setHeader("Content-Type", "application/json"));

        Marketplace marketplace = new Marketplace(1);
        TassiObject result = marketplace.getWalletHistory();

        assertNotNull(result);
        JsonArray movements = result.get("wallet_movements").getAsJsonArray();
        assertNotNull(movements);
        assertEquals(3, movements.size());
        assertEquals("Credit", movements.get(0).getAsJsonObject().get("action").getAsString());
        assertEquals("Debit", movements.get(2).getAsJsonObject().get("action").getAsString());
    }

    @Test
    void testGetWalletHistoryEmpty() throws ApiConnectionException, InvalidRequestException {
        String mockResponse = "{\"wallet_movements\": []}";

        mockServer.enqueue(new MockResponse()
                .setBody(mockResponse)
                .setHeader("Content-Type", "application/json"));

        Marketplace marketplace = new Marketplace(1);
        TassiObject result = marketplace.getWalletHistory();

        assertNotNull(result);
        JsonArray movements = result.get("wallet_movements").getAsJsonArray();
        assertNotNull(movements);
        assertEquals(0, movements.size());
    }

    @Test
    void testMarketplaceStatusManagement() throws ApiConnectionException, InvalidRequestException {
        // Deactivate
        String deactivateResponse = "{\"id\": 1, \"is_active\": false}";

        mockServer.enqueue(new MockResponse()
                .setBody(deactivateResponse)
                .setHeader("Content-Type", "application/json"));

        Map<String, Object> deactivateParams = new HashMap<>();
        deactivateParams.put("is_active", false);

        TassiObject deactivated = Marketplace.update(1, deactivateParams);
        assertFalse(deactivated.getBoolean("is_active"));

        // Reactivate
        String activateResponse = "{\"id\": 1, \"is_active\": true}";

        mockServer.enqueue(new MockResponse()
                .setBody(activateResponse)
                .setHeader("Content-Type", "application/json"));

        Map<String, Object> activateParams = new HashMap<>();
        activateParams.put("is_active", true);

        TassiObject activated = Marketplace.update(1, activateParams);
        assertTrue(activated.getBoolean("is_active"));
    }
}