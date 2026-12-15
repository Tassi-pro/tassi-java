package pro.tassi;

import java.util.List;

/** Package statuses, as sent in {@code status} and in {@code package.*} webhook events. */
public final class PackageStatus {
  public static final String CREATED = "created";
  public static final String PENDING_CARRIER_CONFIRMATION = "pending_carrier_confirmation";
  public static final String CONFIRMED = "confirmed";
  public static final String LABEL_PRINTED = "label_printed";
  public static final String AWAITING_PICKUP = "awaiting_pickup";
  public static final String PICKED_UP = "picked_up";
  public static final String IN_TRANSIT = "in_transit";
  public static final String OUT_FOR_DELIVERY = "out_for_delivery";
  public static final String DELIVERY_ATTEMPTED = "delivery_attempted";

  /** Kept after the last failed attempt, before going back to the sender. */
  public static final String ON_HOLD = "on_hold";

  /** Stopped at customs, waiting for an action. */
  public static final String CUSTOMS_HOLD = "customs_hold";

  /** On its way back to the sender. */
  public static final String RETURNING = "returning";

  public static final String DELIVERED = "delivered";
  public static final String CONFIRM_DELIVERED = "confirm_delivered";
  public static final String EXCEPTION = "exception";
  public static final String CANCELLED = "cancelled";
  public static final String ROUTE_REJECTED = "route_rejected";
  public static final String RETURNED = "returned";

  /** Statuses after which the package no longer changes. */
  public static final List<String> FINAL =
      List.of(DELIVERED, CONFIRM_DELIVERED, CANCELLED, ROUTE_REJECTED, RETURNED);

  private PackageStatus() {}
}
