package pro.tassi.exception;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/** HTTP 409 on a request sent with an Idempotency-Key: the same key is still being processed. */
public class IdempotencyException extends ConflictException {
  private static final long serialVersionUID = 1L;

  public IdempotencyException(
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
