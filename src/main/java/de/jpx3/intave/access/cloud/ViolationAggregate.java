package de.jpx3.intave.access.cloud;

import de.jpx3.intave.access.check.Check;

import java.util.Objects;
import java.util.Optional;

public final class ViolationAggregate {
  private final String checkName;
  private final String message;
  private final int count;

  public ViolationAggregate(String checkName, String message, int count) {
    if (count < 0) {
      throw new IllegalArgumentException("Violation count must be non-negative");
    }
    this.checkName = Objects.requireNonNull(checkName, "checkName");
    this.message = Objects.requireNonNull(message, "message");
    this.count = count;
  }

  public String checkName() {
    return checkName;
  }

  public Optional<Check> check() {
    return Optional.ofNullable(Check.fromName(checkName));
  }

  public String message() {
    return message;
  }

  public int count() {
    return count;
  }
}
