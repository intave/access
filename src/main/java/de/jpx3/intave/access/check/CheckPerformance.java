package de.jpx3.intave.access.check;

import java.time.Duration;
import java.util.Optional;

public final class CheckPerformance {
  private final Duration interval;
  private final long executions;
  private final Duration totalProcessingTime;
  private final Duration p99ProcessingTime;

  public CheckPerformance(Duration interval, long executions, Duration totalProcessingTime) {
    this(interval, executions, totalProcessingTime, null);
  }

  public CheckPerformance(
    Duration interval, long executions, Duration totalProcessingTime, Duration p99ProcessingTime
  ) {
    if (interval.isZero() || interval.isNegative()) {
      throw new IllegalArgumentException("Measurement interval must be positive");
    }
    if (executions < 0) {
      throw new IllegalArgumentException("Execution count must be non-negative");
    }
    validateProcessingTime(totalProcessingTime, executions);
    if (p99ProcessingTime != null) {
      validateProcessingTime(p99ProcessingTime, executions);
    }
    this.interval = interval;
    this.executions = executions;
    this.totalProcessingTime = totalProcessingTime;
    this.p99ProcessingTime = executions == 0 ? null : p99ProcessingTime;
  }

  private static void validateProcessingTime(Duration duration, long executions) {
    if (duration.isNegative()) {
      throw new IllegalArgumentException("Processing time must be non-negative");
    }
    if (executions == 0 && !duration.isZero()) {
      throw new IllegalArgumentException("Processing time requires at least one execution");
    }
  }

  public Duration interval() {
    return interval;
  }

  public long executions() {
    return executions;
  }

  public double executionsPerSecond() {
    double seconds = interval.getSeconds() + interval.getNano() / 1_000_000_000.0;
    return executions / seconds;
  }

  public Duration totalProcessingTime() {
    return totalProcessingTime;
  }

  public Optional<Duration> averageProcessingTime() {
    return executions == 0 ? Optional.empty() : Optional.of(totalProcessingTime.dividedBy(executions));
  }

  public Optional<Duration> p99ProcessingTime() {
    return Optional.ofNullable(p99ProcessingTime);
  }
}
