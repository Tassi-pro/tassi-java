package pro.tassi.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** The API answered with an error status. API format: {@code {message, errors, model}}. */
public class ApiException extends TassiException {
  private static final long serialVersionUID = 1L;
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final int statusCode;
  private final List<String> messages;
  private final transient JsonNode errors;
  private final String model;
  private final String responseBody;

  public ApiException(
      String message,
      int statusCode,
      List<String> messages,
      JsonNode errors,
      String model,
      String responseBody) {
    super(message);
    this.statusCode = statusCode;
    this.messages = Collections.unmodifiableList(new ArrayList<>(messages));
    this.errors = errors != null ? errors : JsonNodeFactory.instance.objectNode();
    this.model = model;
    this.responseBody = responseBody != null ? responseBody : "";
  }

  /**
   * Builds the exception that matches the status.
   *
   * @param withIdempotencyKey true when the request carried an Idempotency-Key: a 409 then means
   *     "same key still in progress".
   */
  public static ApiException fromResponse(int statusCode, String body, boolean withIdempotencyKey) {
    List<String> messages = new ArrayList<>();
    JsonNode errors = JsonNodeFactory.instance.objectNode();
    String model = null;

    JsonNode data = parse(body);
    if (data != null && data.isObject()) {
      messages = readMessages(data.get("message"));
      if (data.get("errors") != null && data.get("errors").isObject()) {
        errors = data.get("errors");
      }
      if (data.get("model") != null && data.get("model").isTextual()) {
        model = data.get("model").asText();
      }
    }

    String summary =
        messages.isEmpty()
            ? "HTTP error " + statusCode + " returned by the Tassi API"
            : String.join("; ", messages);
    // The details carry the real reason: "Package invalid" alone says nothing.
    List<String> details = errorDetails(errors);
    String message = details.isEmpty() ? summary : summary + ": " + String.join("; ", details);

    return create(statusCode, withIdempotencyKey, message, messages, errors, model, body);
  }

  private static ApiException create(
      int status,
      boolean withKey,
      String message,
      List<String> messages,
      JsonNode errors,
      String model,
      String body) {
    if (status == 400) {
      return new InvalidRequestException(message, status, messages, errors, model, body);
    } else if (status == 401) {
      return new AuthenticationException(message, status, messages, errors, model, body);
    } else if (status == 403) {
      return new PermissionException(message, status, messages, errors, model, body);
    } else if (status == 404) {
      return new NotFoundException(message, status, messages, errors, model, body);
    } else if (status == 409) {
      return withKey
          ? new IdempotencyException(message, status, messages, errors, model, body)
          : new ConflictException(message, status, messages, errors, model, body);
    } else if (status == 422) {
      return new UnprocessableEntityException(message, status, messages, errors, model, body);
    } else if (status == 429) {
      return new RateLimitException(message, status, messages, errors, model, body);
    } else if (status >= 500) {
      return new ServerException(message, status, messages, errors, model, body);
    }
    return new ApiException(message, status, messages, errors, model, body);
  }

  private static JsonNode parse(String body) {
    try {
      return body == null ? null : MAPPER.readTree(body);
    } catch (JsonProcessingException e) {
      // Non-JSON body (an HTML error page, for instance): the default message is used.
      return null;
    }
  }

  /** {base: ["..."], weight: ["..."]} gives ["...", "weight: ..."]. */
  private static List<String> errorDetails(JsonNode errors) {
    List<String> details = new ArrayList<>();
    Iterator<Map.Entry<String, JsonNode>> fields = errors.fields();
    while (fields.hasNext()) {
      Map.Entry<String, JsonNode> field = fields.next();
      for (String detail : readMessages(field.getValue())) {
        details.add("base".equals(field.getKey()) ? detail : field.getKey() + ": " + detail);
      }
    }
    return details;
  }

  private static List<String> readMessages(JsonNode raw) {
    List<String> messages = new ArrayList<>();
    if (raw == null) {
      return messages;
    }
    if (raw.isTextual()) {
      messages.add(raw.asText());
    } else if (raw.isArray()) {
      for (JsonNode item : raw) {
        if (item.isTextual() || item.isNumber() || item.isBoolean()) {
          messages.add(item.asText());
        }
      }
    }
    return messages;
  }

  public int getStatusCode() {
    return statusCode;
  }

  public List<String> getMessages() {
    return messages;
  }

  /** The {@code errors} object of the response, empty when absent. */
  public JsonNode getErrors() {
    return errors;
  }

  public String getModel() {
    return model;
  }

  public String getResponseBody() {
    return responseBody;
  }

  /** True when the same request may succeed later. */
  public boolean isTemporary() {
    return false;
  }
}
