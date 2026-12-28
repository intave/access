package ac.intave.access.check;

import java.util.Objects;

public final class ViolationKey {
  public static final ViolationKey AUTOCLICKER_SPEED_LIMIT = of(Check.AUTOCLICKER, "speed-limit.thresholds");
  public static final ViolationKey CLOUD_DETECTION = of(Check.CLOUD, "detection.thresholds");
  public static final ViolationKey HITBOX_MISS = of(Check.HITBOX, "applicable-thresholds.hitbox");
  public static final ViolationKey HITBOX_REACH = of(Check.HITBOX, "applicable-thresholds.reach");
  public static final ViolationKey HITBOX_TIMEOUT = of(Check.HITBOX, "timeout");
  public static final ViolationKey INTERACTION_ENTITY_CURSOR = of(Check.INTERACTION, "applicable-thresholds.entity-cursor");
  public static final ViolationKey INTERACTION_FAST_STAB = of(Check.INTERACTION, "applicable-thresholds.fast-stab");
  public static final ViolationKey MACRO_SPEAR_SWAP = of(Check.MACRO);
  public static final ViolationKey MACRO_STATISTICS = of(Check.MACRO, "statistics");
  @Deprecated public static final ViolationKey AUTOCLICKER_SPEAR_SWAP = MACRO_SPEAR_SWAP;
  public static final ViolationKey PROTOCOL_ELYTRA_INPUT = of(Check.PROTOCOL, "applicable-thresholds.elytra-input");
  public static final ViolationKey TIMER_MICROBLINK = of(Check.TIMER, "microblink");
  @Deprecated public static final ViolationKey TIMER_STATISTICS = MACRO_STATISTICS;

  private final Check check;
  private final String threshold;

  private ViolationKey(Check check, String threshold) {
    if (threshold.trim().isEmpty()) {
      throw new IllegalArgumentException("Threshold path must not be blank");
    }
    this.check = check;
    this.threshold = threshold;
  }

  public static ViolationKey of(Check check) {
    return of(check, Check.DEFAULT_THRESHOLD);
  }

  public static ViolationKey of(Check check, String threshold) {
    return new ViolationKey(Check.owner(check, threshold), Check.canonicalThreshold(check.key(), threshold));
  }

  public static ViolationKey of(String checkName) {
    return of(checkName, Check.DEFAULT_THRESHOLD);
  }

  public static ViolationKey of(String checkName, String threshold) {
    Check check = Check.owner(Check.fromName(checkName), threshold);
    if (check == null) {
      throw new UnknownCheckException("Unknown check " + checkName);
    }
    return new ViolationKey(check, Check.canonicalThreshold(checkName, threshold));
  }

  public Check check() {
    return check;
  }

  public String threshold() {
    return threshold;
  }

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof ViolationKey)) {
      return false;
    }
    ViolationKey key = (ViolationKey) other;
    return check == key.check && threshold.equals(key.threshold);
  }

  @Override
  public int hashCode() {
    return Objects.hash(check, threshold);
  }

  @Override
  public String toString() {
    return check.key() + "." + threshold;
  }
}
