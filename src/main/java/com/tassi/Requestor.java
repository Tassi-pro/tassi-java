package com.tassi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tassi.exception.ApiConnectionException;
import okhttp3.*;

import javax.net.ssl.*;
import java.io.IOException;
import java.security.cert.X509Certificate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Gestionnaire des requêtes HTTP vers l'API Tassi
 */
public class Requestor {
    private static final String SANDBOX_BASE = "https://tassi-api.exanora.com";
    private static final String LIVE_BASE = "https://tassi-api.exanora.com";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private OkHttpClient client;

    public Requestor() {
        this.client = createClient();
    }

    public Requestor(OkHttpClient client) {
        this.client = client;
    }

    private OkHttpClient createClient() {
        OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS);

        if (!Tassi.getVerifySslCerts()) {
            try {
                TrustManager[] trustAllCerts = new TrustManager[]{
                        new X509TrustManager() {
                            @Override
                            public void checkClientTrusted(X509Certificate[] chain, String authType) {}
                            @Override
                            public void checkServerTrusted(X509Certificate[] chain, String authType) {}
                            @Override
                            public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[]{}; }
                        }
                };

                SSLContext sslContext = SSLContext.getInstance("SSL");
                sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
                builder.sslSocketFactory(sslContext.getSocketFactory(), (X509TrustManager) trustAllCerts[0]);
                builder.hostnameVerifier((hostname, session) -> true);
            } catch (Exception e) {
                // Ignore
            }
        }

        return builder.build();
    }

    public TassiResponse request(String method, String path, Map<String, Object> params, Map<String, String> headers)
            throws ApiConnectionException {
        String url = buildUrl(path);
        Request.Builder requestBuilder = new Request.Builder();

        // Headers par défaut
        Map<String, String> defaultHeaders = getDefaultHeaders();
        for (Map.Entry<String, String> header : defaultHeaders.entrySet()) {
            requestBuilder.addHeader(header.getKey(), header.getValue());
        }

        // Headers personnalisés
        if (headers != null) {
            for (Map.Entry<String, String> header : headers.entrySet()) {
                requestBuilder.addHeader(header.getKey(), header.getValue());
            }
        }

        // Construction de la requête selon la méthode
        if (method.equalsIgnoreCase("GET") || method.equalsIgnoreCase("DELETE")) {
            if (params != null && !params.isEmpty()) {
                HttpUrl.Builder urlBuilder = HttpUrl.parse(url).newBuilder();
                for (Map.Entry<String, Object> param : params.entrySet()) {
                    urlBuilder.addQueryParameter(param.getKey(),
                            param.getValue() != null ? param.getValue().toString() : "");
                }
                url = urlBuilder.build().toString();
            }
            requestBuilder.url(url);
            if (method.equalsIgnoreCase("DELETE")) {
                requestBuilder.delete();
            }
        } else {
            requestBuilder.url(url);
            String jsonBody = "{}";
            if (params != null && !params.isEmpty()) {
                jsonBody = Util.mapToJson(params).toString();
            }
            RequestBody body = RequestBody.create(jsonBody, JSON);

            if (method.equalsIgnoreCase("POST")) {
                requestBuilder.post(body);
            } else if (method.equalsIgnoreCase("PUT")) {
                requestBuilder.put(body);
            } else if (method.equalsIgnoreCase("PATCH")) {
                requestBuilder.patch(body);
            }
        }

        Request request = requestBuilder.build();

        try {
            Response response = client.newCall(request).execute();
            String responseBody = response.body() != null ? response.body().string() : "";

            if (!response.isSuccessful()) {
                throw new ApiConnectionException(
                        "API Error (" + response.code() + "): " + responseBody,
                        response.code(),
                        request,
                        response
                );
            }

            JsonObject data = responseBody.isEmpty()
                    ? new JsonObject()
                    : JsonParser.parseString(responseBody).getAsJsonObject();

            Map<String, Object> options = new HashMap<>();
            options.put("environment", Tassi.getEnvironment());

            return new TassiResponse(data, options);

        } catch (IOException e) {
            throw new ApiConnectionException("Request error: " + e.getMessage());
        }
    }

    private String getBaseUrl() {
        String apiBase = Tassi.getApiBase();
        if (apiBase != null && !apiBase.isEmpty()) {
            return apiBase;
        }
        return Tassi.getEnvironment().equals("live") ? LIVE_BASE : SANDBOX_BASE;
    }

    private String buildUrl(String path) {
        return getBaseUrl() + path;
    }

    private Map<String, String> getDefaultHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Version", Tassi.VERSION);
        headers.put("X-Source", "Tassi JavaLib");
        headers.put("Authorization", "Bearer " + Tassi.getApiKey());
        headers.put("Content-Type", "application/json");
        headers.put("Accept", "application/json");
        return headers;
    }
}