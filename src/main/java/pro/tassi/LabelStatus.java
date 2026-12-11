package pro.tassi;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Shipping label statuses. */
public final class LabelStatus {
  public static final String GENERATED = "generated";
  public static final String PRINTED = "printed";
  public static final String FAILED = "failed";
  public static final String EXPIRED = "expired";

  /** Statuses of a label that can be printed. */
  public static final List<String> PRINTABLE =
      Collections.unmodifiableList(Arrays.asList(GENERATED, PRINTED));

  private LabelStatus() {}
}
