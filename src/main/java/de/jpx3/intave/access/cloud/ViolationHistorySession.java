package de.jpx3.intave.access.cloud;

import de.jpx3.intave.access.check.Check;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

public final class ViolationHistorySession {
  private final Instant startedAt;
  private final Instant stoppedAt;
  private final Playtime playtime;
  private final int joins;
  private final List<ViolationAggregate> violations;

  public ViolationHistorySession(List<ViolationAggregate> violations) {
    this(null, null, 0, 0, 0, violations);
  }

  public ViolationHistorySession(
    Instant startedAt, Instant stoppedAt, long activeTicks, long passiveTicks, int joins,
    List<ViolationAggregate> violations
  ) {
    if (startedAt == null && (stoppedAt != null || activeTicks != 0 || passiveTicks != 0 || joins != 0)) {
      throw new IllegalArgumentException("Session metadata requires a start time");
    }
    if (stoppedAt != null && stoppedAt.isBefore(startedAt)) {
      throw new IllegalArgumentException("Session ends before it starts");
    }
    if (joins < 0) {
      throw new IllegalArgumentException("Join count must be non-negative");
    }
    this.startedAt = startedAt;
    this.stoppedAt = stoppedAt;
    this.playtime = new Playtime(activeTicks, passiveTicks);
    this.joins = joins;
    List<ViolationAggregate> copy = new ArrayList<>(violations);
    copy.forEach(Objects::requireNonNull);
    this.violations = Collections.unmodifiableList(copy);
  }

  public Optional<Instant> startedAt() {
    return Optional.ofNullable(startedAt);
  }

  public Optional<Instant> stoppedAt() {
    return Optional.ofNullable(stoppedAt);
  }

  public boolean ongoing() {
    return startedAt != null && stoppedAt == null;
  }

  public OptionalInt joins() {
    return startedAt == null ? OptionalInt.empty() : OptionalInt.of(joins);
  }

  public Optional<Duration> activePlaytime() {
    return startedAt == null ? Optional.empty() : Optional.of(playtime.active());
  }

  public Optional<Duration> passivePlaytime() {
    return startedAt == null ? Optional.empty() : Optional.of(playtime.passive());
  }

  public Optional<Duration> playtime() {
    return startedAt == null ? Optional.empty() : Optional.of(playtime.total());
  }

  public List<ViolationAggregate> violations() {
    return violations;
  }

  public long totalViolations() {
    return violations.stream().mapToLong(ViolationAggregate::count).sum();
  }

  public long totalViolations(Check check) {
    Objects.requireNonNull(check, "check");
    return violations.stream()
      .filter(entry -> entry.check().orElse(null) == check)
      .mapToLong(ViolationAggregate::count)
      .sum();
  }
}
