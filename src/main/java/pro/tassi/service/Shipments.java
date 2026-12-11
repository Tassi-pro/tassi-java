package pro.tassi.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pro.tassi.Currency;
import pro.tassi.RequestOptions;
import pro.tassi.exception.InvalidParametersException;
import pro.tassi.http.HttpTransport;

/**
 * Shipments. {@code create} returns the delivery options; {@code confirm} with the {@code route.id}
 * of the chosen option holds the funds.
 *
 * <p>Warning: in {@code delivery_options}, {@code cost} is the price WITHOUT the commission. The
 * amount held is the {@code total_price} from {@code rates().get()} for the same option.
 */
public final class Shipments extends AbstractService {
  public Shipments(HttpTransport transport) {
    super(transport);
  }

  /** Same as {@link #create(Map, RequestOptions)} with no option. */
  public JsonNode create(Map<String, Object> params) {
    return create(params, RequestOptions.empty());
  }

  /**
   * Creates the shipment and returns its delivery options.
   *
   * <p>Options: {@code idempotencyKey}, {@code international} (true if destination and pickup are
   * in different countries: an HS code is then required for every item).
   *
   * @return {@code {shipment: {...}, delivery_options: [...]}}
   */
  public JsonNode create(Map<String, Object> params, RequestOptions options) {
    validateCreate(params, options.international());

    return transport.call("POST", "/shipments").body(params).idempotencyKey(key(options)).send();
  }

  /** Same as {@link #confirm(long, RequestOptions)} with no option. */
  public JsonNode confirm(long routeId) {
    return confirm(routeId, RequestOptions.empty());
  }

  /**
   * Chooses an option (its {@code route.id}) and holds the funds. Option: {@code idempotencyKey}.
   *
   * @return {@code {message, data: {package, confirmed_route, transport_requests}}}
   */
  public JsonNode confirm(long routeId, RequestOptions options) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("route_id", Long.parseLong(id(routeId)));

    return transport
        .call("POST", "/shipments/confirm")
        .body(body)
        .idempotencyKey(key(options))
        .send();
  }

  /** Cancels before the package departs. Options: {@code reason}, {@code idempotencyKey}. */
  public JsonNode cancel(long id, RequestOptions options) {
    String path = "/shipments/" + id(id) + "/cancel";
    Map<String, Object> body = null;
    if (options.reason() != null) {
      body = new LinkedHashMap<>();
      body.put("reason", options.reason());
    }
    return transport.call("POST", path).body(body).idempotencyKey(key(options)).send();
  }

  /** Same as {@link #cancel(long, RequestOptions)} with no option. */
  public JsonNode cancel(long id) {
    return cancel(id, RequestOptions.empty());
  }

  /**
   * @return {@code {package: {...}}}
   */
  public JsonNode get(long id) {
    return transport.call("GET", "/packages/" + id(id)).send();
  }

  /** Same as {@link #search(RequestOptions)} with no option. */
  public JsonNode search() {
    return search(RequestOptions.empty());
  }

  /**
   * Options: {@code searchQuery} (sent as {@code q}), {@code page}, {@code perPage}.
   *
   * @return {@code {data: [...], pagination: {...}}}
   */
  public JsonNode search(RequestOptions options) {
    Map<String, Object> query = new LinkedHashMap<>();
    query.put("q", options.searchQuery());
    query.put("page", options.page());
    query.put("per_page", options.perPage());

    return transport.call("GET", "/shipments/search").query(query).send();
  }

  /**
   * Finds a delivery option by its type in the {@link #create(Map)} response. Never charge its
   * {@code cost}.
   *
   * @return the option, or null
   */
  public static JsonNode findOption(JsonNode createResponse, String optionType) {
    for (JsonNode option : createResponse.path("delivery_options")) {
      if (optionType.equals(option.path("option_type").asText(null))) {
        return option;
      }
    }
    return null;
  }

  private static void validateCreate(Map<String, Object> params, boolean international) {
    List<String> problems = new ArrayList<>();

    if (params.get("pickup_point_id") == null && params.get("pickup_point") == null) {
      problems.add("The pickup point is required.");
    }

    // An existing customer (customer_id) or a new one (customer).
    if (params.get("customer_id") == null) {
      Map<String, Object> customer = asMap(params.get("customer"));
      if (customer == null) {
        problems.add("The customer is required.");
      } else {
        String[][] required = {
          {"firstname", "first name"},
          {"lastname", "last name"},
          {"email", "email"},
          {"phone_number", "phone number"},
          {"address", "address"}
        };
        for (String[] field : required) {
          if (isBlank(customer.get(field[0]))) {
            String suffix = "address".equals(field[0]) ? ", even with GPS coordinates" : "";
            problems.add("Customer: " + field[1] + " is required" + suffix + ".");
          }
        }
      }
    }

    Map<String, Object> pack = asMap(params.get("package"));
    if (pack == null) {
      problems.add("The package is required.");
    } else {
      Double weight = numeric(pack.get("weight"));
      if (weight == null || weight <= 0) {
        problems.add("The package weight must be greater than 0 kg.");
      }
      Object currency = pack.get("currency");
      if (currency != null && !Currency.EUR.equalsIgnoreCase(currency.toString())) {
        problems.add("Only the euro (EUR) is accepted.");
      }

      Object items = pack.get("items");
      if (!(items instanceof Iterable) || !((Iterable<?>) items).iterator().hasNext()) {
        problems.add("The package must contain at least one item.");
      } else {
        int position = 0;
        for (Object raw : (Iterable<?>) items) {
          position++; // "Item 1", more natural than "Item 0"
          Map<String, Object> item = asMap(raw);
          if (item == null) {
            problems.add("Item " + position + ": invalid format.");
            continue;
          }
          if (isBlank(item.get("description"))) {
            problems.add("Item " + position + ": description is required.");
          }
          Object quantity = item.get("quantity");
          boolean wholeNumber =
              quantity instanceof Integer || quantity instanceof Long || quantity instanceof Short;
          if (!wholeNumber || ((Number) quantity).longValue() < 1) {
            problems.add("Item " + position + ": quantity must be an integer of at least 1.");
          }
          Double unitValue = numeric(item.get("unit_value"));
          if (unitValue == null || unitValue < 0) {
            problems.add("Item " + position + ": unit value is required.");
          }
          if (international && isBlank(item.get("hs_code"))) {
            problems.add(
                "Item " + position + ": HS code is required for an international shipment.");
          }
        }
      }
    }

    if (!problems.isEmpty()) {
      throw new InvalidParametersException(problems);
    }
  }
}
