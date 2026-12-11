package pro.tassi.exception;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/** HTTP 404: the resource does not exist. */
public class NotFoundException extends ApiException {
  private static final long serialVersionUID = 1L;

  public NotFoundException(
      String message,
      int statusCode,
      List<String> messages,
      JsonNode errors,
      String model,
      String responseBody) {
    super(message, statusCode, messages, errors, model, responseBody);
  }
}
