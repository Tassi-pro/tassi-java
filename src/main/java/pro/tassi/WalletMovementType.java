package pro.tassi;

import java.util.List;

/** Wallet movement types, for {@code wallet().history()}. */
public final class WalletMovementType {
  public static final String CREDIT = "credit";
  public static final String DEBIT = "debit";

  public static final List<String> ALL = List.of(CREDIT, DEBIT);

  private WalletMovementType() {}
}
