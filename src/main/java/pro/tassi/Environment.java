package pro.tassi;

/** The Tassi environment a client talks to. Sandbox is the default. */
public enum Environment {
  SANDBOX("https://sandbox-api.tassi.pro"),
  PRODUCTION("https://api.tassi.pro");

  private final String baseUrl;

  Environment(String baseUrl) {
    this.baseUrl = baseUrl;
  }

  String baseUrl() {
    return baseUrl;
  }
}
