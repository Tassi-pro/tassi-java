package pro.tassi;

import java.util.List;

/** Shipping label statuses. */
public final class LabelStatus {
  public static final String GENERATED = "generated";
  public static final String PRINTED = "printed";
  public static final String FAILED = "failed";
  public static final String EXPIRED = "expired";

  /** Statuses of a label that can be printed. */
  public static final List<String> PRINTABLE = List.of(GENERATED, PRINTED);

  private LabelStatus() {}
}
