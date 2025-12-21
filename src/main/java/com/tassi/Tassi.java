package com.tassi;

/**
 * Configuration principale pour l'API Tassi
 */
public class Tassi {
    public static final String VERSION = "1.0.0";

    private static String apiKey = null;
    private static String apiBase = null;
    private static String environment = "sandbox";
    private static boolean verifySslCerts = true;

    public static String getApiKey() {
        return apiKey;
    }

    public static void setApiKey(String apiKey) {
        Tassi.apiKey = apiKey;
    }

    public static String getApiBase() {
        return apiBase;
    }

    public static void setApiBase(String apiBase) {
        Tassi.apiBase = apiBase;
    }

    public static String getEnvironment() {
        return environment;
    }

    public static void setEnvironment(String environment) {
        if (!environment.equals("sandbox") && !environment.equals("live")) {
            throw new IllegalArgumentException("Environment must be 'sandbox' or 'live'");
        }
        Tassi.environment = environment;
    }

    public static boolean getVerifySslCerts() {
        return verifySslCerts;
    }

    public static void setVerifySslCerts(boolean verify) {
        Tassi.verifySslCerts = verify;
    }
}