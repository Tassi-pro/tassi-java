package pro.tassi.exception;

/**
 * No answer: network down or timeout, after the retries. A creation may have succeeded: retry with
 * the same idempotency key.
 */
public class NetworkException extends TassiException {
  private static final long serialVersionUID = 1L;

  public NetworkException(String message, Throwable cause) {
    super(message, cause);
  }
}
