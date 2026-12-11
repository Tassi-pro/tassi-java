package pro.tassi.exception;

/** Webhook signature missing, invalid or too old. */
public class SignatureVerificationException extends TassiException {
  private static final long serialVersionUID = 1L;

  public SignatureVerificationException(String message) {
    super(message);
  }

  public SignatureVerificationException(String message, Throwable cause) {
    super(message, cause);
  }
}
