package de.jpx3.intave.access.cloud;

import java.time.Duration;

public final class Playtime {
  private static final Duration TICK_DURATION = Duration.ofMillis(50);

  private final Duration active;
  private final Duration passive;

  public Playtime(long activeTicks, long passiveTicks) {
    if (activeTicks < 0 || passiveTicks < 0) {
      throw new IllegalArgumentException("Playtime counters must be non-negative");
    }
    active = TICK_DURATION.multipliedBy(activeTicks);
    passive = TICK_DURATION.multipliedBy(passiveTicks);
  }

  private Playtime(Duration active, Duration passive) {
    this.active = active;
    this.passive = passive;
  }

  public Duration active() {
    return active;
  }

  public Duration passive() {
    return passive;
  }

  public Duration total() {
    return active.plus(passive);
  }

  public Playtime plus(Playtime other) {
    return new Playtime(active.plus(other.active), passive.plus(other.passive));
  }
}
