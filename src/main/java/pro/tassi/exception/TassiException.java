package pro.tassi.exception;

/** Parent of every exception raised by the library. */
public class TassiException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  public TassiException(String message) {
    super(message);
  }

  public TassiException(String message, Throwable cause) {
    super(message, cause);
  }
}
