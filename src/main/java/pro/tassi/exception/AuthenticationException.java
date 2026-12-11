package pro.tassi.exception;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/** HTTP 401: missing or invalid API key. */
public class AuthenticationException extends ApiException {
  private static final long serialVersionUID = 1L;

  public AuthenticationException(
      String message,
      int statusCode,
      List<String> messages,
      JsonNode errors,
      String model,
      String responseBody) {
    super(message, statusCode, messages, errors, model, responseBody);
  }
}
