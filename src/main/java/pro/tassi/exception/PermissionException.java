package pro.tassi.exception;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/** HTTP 403: the key is not allowed to do this. */
public class PermissionException extends ApiException {
  private static final long serialVersionUID = 1L;

  public PermissionException(
      String message,
      int statusCode,
      List<String> messages,
      JsonNode errors,
      String model,
      String responseBody) {
    super(message, statusCode, messages, errors, model, responseBody);
  }
}
