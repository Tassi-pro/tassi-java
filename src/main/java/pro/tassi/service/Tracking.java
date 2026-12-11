package pro.tassi.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import pro.tassi.exception.InvalidParametersException;
import pro.tassi.http.HttpTransport;

/** Public tracking by tracking number. No key is sent. */
public final class Tracking extends AbstractService {
  public Tracking(HttpTransport transport) {
    super(transport);
  }

  /**
   * @return {@code {shipment, segments, tracking_events, progress}}
   */
  public JsonNode get(String trackingNumber) {
    String number = trackingNumber == null ? "" : trackingNumber.trim();
    if (number.isEmpty()) {
      throw new InvalidParametersException("The tracking number is empty.");
    }
    String encoded = URLEncoder.encode(number, StandardCharsets.UTF_8).replace("+", "%20");

    return transport.call("GET", "/tracking/" + encoded).unauthenticated().send();
  }
}
