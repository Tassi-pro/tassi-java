package pro.tassi;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Delivery option types, as in {@code option_type} of rates and delivery options. */
public final class OptionType {
  public static final String EXPRESS = "express";
  public static final String STANDARD = "standard";
  public static final String ECONOMY = "economy";

  public static final List<String> ALL =
      Collections.unmodifiableList(Arrays.asList(EXPRESS, STANDARD, ECONOMY));

  private OptionType() {}
}
