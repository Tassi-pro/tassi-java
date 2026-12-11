package pro.tassi.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pro.tassi.Amount;
import pro.tassi.RequestOptions;
import pro.tassi.WalletMovementType;
import pro.tassi.exception.InvalidParametersException;
import pro.tassi.http.HttpTransport;

public final class Wallet extends AbstractService {
  private static final List<String> AMOUNT_FIELDS =
      Arrays.asList("balance", "held_amount", "available_balance");

  public Wallet(HttpTransport transport) {
    super(transport);
  }

  /**
   * The API returns these amounts as JSON numbers: they come back as strings ("988.65").
   *
   * @return {@code {wallet: {balance, held_amount, available_balance, currency, last_move_date}}}
   */
  public JsonNode get() {
    JsonNode data = transport.call("GET", "/marketplace_module/wallet").send();

    JsonNode wallet = data.get("wallet");
    if (wallet instanceof ObjectNode) {
      ObjectNode object = (ObjectNode) wallet;
      for (String field : AMOUNT_FIELDS) {
        if (object.has(field)) {
          object.put(field, Amount.normalize(object.get(field)));
        }
      }
    }
    return data;
  }

  /** Same as {@link #history(RequestOptions)} with no option. */
  public JsonNode history() {
    return history(RequestOptions.empty());
  }

  /**
   * Options: {@code type} ({@link WalletMovementType}), {@code page}, {@code perPage}.
   *
   * @return {@code {wallet_movements: [...], meta: {...}}}
   */
  public JsonNode history(RequestOptions options) {
    if (options.type() != null && !WalletMovementType.ALL.contains(options.type())) {
      throw new InvalidParametersException("type must be \"credit\" or \"debit\".");
    }
    Map<String, Object> query = new LinkedHashMap<>();
    query.put("type", options.type());
    query.put("page", options.page());
    query.put("per_page", options.perPage());

    return transport.call("GET", "/marketplace_module/wallet/history").query(query).send();
  }
}
