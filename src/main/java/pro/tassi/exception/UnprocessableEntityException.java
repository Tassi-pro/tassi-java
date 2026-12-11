package pro.tassi.exception;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/** HTTP 422: business rule, such as no route available or insufficient funds. */
public class UnprocessableEntityException extends ApiException {
  private static final long serialVersionUID = 1L;

  public UnprocessableEntityException(
      String message,
      int statusCode,
      List<String> messages,
      JsonNode errors,
      String model,
      String responseBody) {
    super(message, statusCode, messages, errors, model, responseBody);
  }
}
