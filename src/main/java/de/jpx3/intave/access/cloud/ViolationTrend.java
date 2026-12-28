package de.jpx3.intave.access.cloud;

import java.time.Duration;
import java.util.List;
import java.util.OptionalDouble;
import java.util.function.ToLongFunction;

public final class ViolationTrend {
  private final Window recent;
  private final Window previous;

  ViolationTrend(
    List<ViolationHistorySession> recent, List<ViolationHistorySession> previous,
    ToLongFunction<ViolationHistorySession> count
  ) {
    this.recent = new Window(recent, count);
    this.previous = new Window(previous, count);
  }

  public Window recent() {
    return recent;
  }

  public Window previous() {
    return previous;
  }

  public double changePerActiveHour() {
    return recent.violationsPerActiveHour() - previous.violationsPerActiveHour();
  }

  public OptionalDouble percentageChange() {
    if (previous.violations() == 0) {
      return OptionalDouble.empty();
    }
    return OptionalDouble.of(100.0 * changePerActiveHour() / previous.violationsPerActiveHour());
  }

  public static final class Window {
    private final long violations;
    private final Duration activePlaytime;

    private Window(List<ViolationHistorySession> sessions, ToLongFunction<ViolationHistorySession> count) {
      violations = sessions.stream().mapToLong(count).sum();
      activePlaytime = sessions.stream()
        .map(session -> session.activePlaytime().get())
        .reduce(Duration.ZERO, Duration::plus);
    }

    public long violations() {
      return violations;
    }

    public Duration activePlaytime() {
      return activePlaytime;
    }

    public double violationsPerActiveHour() {
      double seconds = activePlaytime.getSeconds() + activePlaytime.getNano() / 1_000_000_000.0;
      return violations * 3600.0 / seconds;
    }
  }
}
