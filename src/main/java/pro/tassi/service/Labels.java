package pro.tassi.service;

import com.fasterxml.jackson.databind.JsonNode;
import pro.tassi.LabelStatus;
import pro.tassi.http.HttpTransport;

/**
 * Labels. The {@code download_url} requires no key and expires after 2 hours: re-fetch it when you
 * need to display it, do not store it.
 */
public final class Labels extends AbstractService {
  public Labels(HttpTransport transport) {
    super(transport);
  }

  /**
   * @return {@code {shipping_labels: [...]}}, most recent first
   */
  public JsonNode list(long packageId) {
    return transport.call("GET", "/packages/" + id(packageId) + "/shipping_labels").send();
  }

  /**
   * @return {@code {shipping_label: {...}}}
   */
  public JsonNode get(long packageId, long labelId) {
    return transport
        .call("GET", "/packages/" + id(packageId) + "/shipping_labels/" + id(labelId))
        .send();
  }

  /**
   * Most recent label ready to print.
   *
   * @return the label, or null
   */
  public JsonNode latest(long packageId) {
    for (JsonNode label : list(packageId).path("shipping_labels")) {
      if (LabelStatus.PRINTABLE.contains(label.path("status").asText(null))) {
        return label;
      }
    }
    return null;
  }
}
