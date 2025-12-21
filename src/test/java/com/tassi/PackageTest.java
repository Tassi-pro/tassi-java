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

class PackageTest {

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
    void testAll() throws ApiConnectionException {
        String mockResponse = "{"
            + "\"packages\": ["
            + "  {"
            + "    \"id\": 4,"
            + "    \"tracking_number\": \"tassi_TRK_CFE667F2DB8E9578\","
            + "    \"status\": \"in_transit\","
            + "    \"description\": \"Colis test\","
            + "    \"weight\": \"5.0\","
            + "    \"dimensions\": \"10x10x10\","
            + "    \"declared_value\": \"100.0\","
            + "    \"currency\": \"USD\","
            + "    \"insurance\": false,"
            + "    \"signature_required\": true"
            + "  }"
            + "],"
            + "\"meta\": {"
            + "  \"current_page\": 1,"
            + "  \"total_count\": 4"
            + "}"
            + "}";

        mockServer.enqueue(new MockResponse()
                .setBody(mockResponse)
                .setHeader("Content-Type", "application/json"));

        TassiObject result = TassiPackage.all();

        assertNotNull(result);
        JsonArray packages = result.get("packages").getAsJsonArray();
        assertNotNull(packages);
        assertEquals(1, packages.size());
        assertEquals("tassi_TRK_CFE667F2DB8E9578", packages.get(0).getAsJsonObject().get("tracking_number").getAsString());
        assertEquals("in_transit", packages.get(0).getAsJsonObject().get("status").getAsString());
    }

    @Test
    void testRetrieve() throws ApiConnectionException, InvalidRequestException {
        String mockResponse = "{"
            + "\"package\": {"
            + "  \"id\": 4,"
            + "  \"tracking_number\": \"tassi_TRK_CFE667F2DB8E9578\","
            + "  \"status\": \"in_transit\","
            + "  \"description\": \"Colis test\","
            + "  \"weight\": \"5.0\","
            + "  \"dimensions\": \"10x10x10\","
            + "  \"declared_value\": \"100.0\","
            + "  \"currency\": \"USD\","
            + "  \"insurance\": false,"
            + "  \"signature_required\": true"
            + "}"
            + "}";

        mockServer.enqueue(new MockResponse()
                .setBody(mockResponse)
                .setHeader("Content-Type", "application/json"));

        TassiObject pkg = TassiPackage.retrieve(4);

        assertNotNull(pkg);
        assertEquals(4L, pkg.getId());
        assertEquals("tassi_TRK_CFE667F2DB8E9578", pkg.getString("tracking_number"));
        assertEquals("in_transit", pkg.getString("status"));
        assertEquals("5.0", pkg.getString("weight"));
        assertFalse(pkg.getBoolean("insurance"));
        assertTrue(pkg.getBoolean("signature_required"));
    }

    @Test
    void testRetrieveNullId() {
        assertThrows(InvalidRequestException.class, () -> {
            TassiPackage.retrieve(null);
        });
    }

    @Test
    void testUpdate() throws ApiConnectionException, InvalidRequestException {
        String mockResponse = "{"
            + "\"package\": {"
            + "  \"id\": 4,"
            + "  \"tracking_number\": \"tassi_TRK_CFE667F2DB8E9578\","
            + "  \"status\": \"in_transit\","
            + "  \"description\": \"Colis test contenant accessoires de coiffure\","
            + "  \"weight\": \"15.0\","
            + "  \"dimensions\": \"10x10x10\","
            + "  \"declared_value\": \"100.0\","
            + "  \"currency\": \"USD\""
            + "}"
            + "}";

        mockServer.enqueue(new MockResponse()
                .setBody(mockResponse)
                .setHeader("Content-Type", "application/json"));

        Map<String, Object> params = new HashMap<>();
        params.put("description", "Colis test contenant accessoires de coiffure");
        params.put("weight", "15.0");

        TassiObject pkg = TassiPackage.update(4, params);

        assertNotNull(pkg);
        assertEquals("Colis test contenant accessoires de coiffure", pkg.getString("description"));
        assertEquals("15.0", pkg.getString("weight"));
    }
}