package pro.tassi.exception;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/** HTTP 429: too many requests. */
public class RateLimitException extends ApiException {
  private static final long serialVersionUID = 1L;

  public RateLimitException(
      String message,
      int statusCode,
      List<String> messages,
      JsonNode errors,
      String model,
      String responseBody) {
    super(message, statusCode, messages, errors, model, responseBody);
  }

  @Override
  public boolean isTemporary() {
    return true;
  }
}
