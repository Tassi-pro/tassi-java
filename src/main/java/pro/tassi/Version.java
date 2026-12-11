package pro.tassi;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** The library version. Single source: the pom, copied into a filtered resource at build time. */
final class Version {
  static final String VALUE = load();

  private Version() {}

  private static String load() {
    try (InputStream in = Version.class.getResourceAsStream("/tassi-version.properties")) {
      if (in != null) {
        Properties properties = new Properties();
        properties.load(in);
        String version = properties.getProperty("version");
        if (version != null && !version.isEmpty() && !version.startsWith("${")) {
          return version;
        }
      }
    } catch (IOException e) {
      // Falls through to the placeholder below: the version only feeds the User-Agent.
    }
    return "unknown";
  }
}
