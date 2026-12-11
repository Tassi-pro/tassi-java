package pro.tassi.exception;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Parameters rejected before the call. {@link #getProblems()} lists all of them, in plain words.
 */
public class InvalidParametersException extends TassiException {
  private static final long serialVersionUID = 1L;

  private final List<String> problems;

  public InvalidParametersException(List<String> problems) {
    super(String.join(" ", problems));
    this.problems = Collections.unmodifiableList(new ArrayList<>(problems));
  }

  public InvalidParametersException(String problem) {
    this(Collections.singletonList(problem));
  }

  public List<String> getProblems() {
    return problems;
  }
}
