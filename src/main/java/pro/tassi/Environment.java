package pro.tassi;

/** The Tassi environment a client talks to. Sandbox is the default. */
public enum Environment {
  SANDBOX("sandbox", "https://sandbox-api.tassi.pro"),
  PRODUCTION("production", "https://api.tassi.pro");

  private final String value;
  private final String baseUrl;

  Environment(String value, String baseUrl) {
    this.value = value;
    this.baseUrl = baseUrl;
  }

  /** The name used by the API and the docs: "sandbox" or "production". */
  public String value() {
    return value;
  }

  String baseUrl() {
    return baseUrl;
  }
}
