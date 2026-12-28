package de.jpx3.intave.access.cloud;

import de.jpx3.intave.access.check.Check;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ViolationTrendTest {
  private static final Instant START = Instant.parse("2026-01-01T10:00:00Z");

  @Test
  void comparesTheLatestTwoWindowsByTotalActiveTimeRegardlessOfInputOrder() {
    ViolationHistory history = history(
      session(1, 60, "Movement", 99),
      session(4, 15, "physics", 3),
      session(3, 60, "Movement", 2),
      session(5, 45, "FutureCheck", 5),
      session(2, 60, "Movement", 2)
    );
    ViolationTrend movement = history.trend(Check.MOVEMENT, 2).get();
    assertEquals(3, movement.recent().violations());
    assertEquals(Duration.ofHours(1), movement.recent().activePlaytime());
    assertEquals(3.0, movement.recent().violationsPerActiveHour());
    assertEquals(4, movement.previous().violations());
    assertEquals(Duration.ofHours(2), movement.previous().activePlaytime());
    assertEquals(2.0, movement.previous().violationsPerActiveHour());
    assertEquals(1.0, movement.changePerActiveHour());
    assertEquals(50.0, movement.percentageChange().getAsDouble());
    assertEquals(8.0, history.trend(2).get().recent().violationsPerActiveHour());
    assertEquals(-100.0, history.trend(Check.MOVEMENT, 1).get().percentageChange().getAsDouble());
    assertEquals(111, history.totalViolations());
  }

  @Test
  void skipsUnfinishedUntimedAndPassiveSessionsAndRequiresTwoFullWindows() {
    ViolationAggregate row = new ViolationAggregate("Movement", "Example", 10);
    ViolationHistory history = history(
      new ViolationHistorySession(Collections.singletonList(row)),
      new ViolationHistorySession(START, null, 20, 0, 1, Collections.singletonList(row)),
      session(3, 0, "Movement", 10),
      session(2, 30, "Movement", 2),
      session(1, 30, "Hitbox", 5)
    );
    assertFalse(history.trend(2).isPresent());
    assertFalse(history.trend(Integer.MAX_VALUE).isPresent());
    assertThrows(IllegalArgumentException.class, () -> history.trend(0));
    assertThrows(IllegalArgumentException.class, () -> history.trend(Check.MOVEMENT, -1));
    ViolationTrend trend = history.trend(Check.MOVEMENT, 1).get();
    assertEquals(4.0, trend.changePerActiveHour());
    assertFalse(trend.percentageChange().isPresent());
    assertEquals(37, history.totalViolations());
  }

  private ViolationHistory history(ViolationHistorySession... sessions) {
    return new ViolationHistory(UUID.randomUUID(), Arrays.asList(sessions));
  }

  private ViolationHistorySession session(int day, int minutes, String check, int count) {
    Instant start = START.plus(Duration.ofDays(day));
    return new ViolationHistorySession(start, start.plus(Duration.ofHours(2)), minutes * 1200L, 600, 1,
      Collections.singletonList(new ViolationAggregate(check, "Example", count)));
  }
}
