package de.jpx3.intave.access.check;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CheckAccessTest {
  @Test
  void settingsCapturePublicScalarsAndPreserveTypes() {
    Map<String, Object> values = new HashMap<>();
    values.put("speed-limit.max-cps", 20);
    values.put("speed-limit.enabled", false);
    values.put("mitigation", "careful");
    CheckSettings settings = new CheckSettings(values);
    values.clear();

    assertEquals(20, settings.get("speed-limit.max-cps", Number.class).get());
    assertFalse(settings.get("speed-limit.enabled", Boolean.class).get());
    assertEquals("careful", settings.get("mitigation", String.class).get());
    assertFalse(settings.get("speed-limit.max-cps", String.class).isPresent());
    assertFalse(settings.get("missing", Boolean.class).isPresent());
    assertThrows(UnsupportedOperationException.class, () -> settings.values().clear());
  }

  @Test
  void rejectsPrivateCloudTokensAndMutableConfigurationObjects() {
    assertRejectedSetting("token", "value");
    assertRejectedSetting("cloud.token", "value");
    assertRejectedSetting(" ", "value");
    assertRejectedSetting("limit", new AtomicInteger());
    assertRejectedSetting("nested", Collections.emptyMap());
  }

  private void assertRejectedSetting(String path, Object value) {
    assertThrows(IllegalArgumentException.class, () -> new CheckSettings(Collections.singletonMap(path, value)));
  }

  @Test
  void timingSamplesPreserveNanosecondsAndFractionalIntervals() {
    CheckPerformance timing = new CheckPerformance(
      Duration.ofMillis(250), 4, Duration.ofNanos(1200), Duration.ofNanos(550)
    );
    assertEquals(Duration.ofMillis(250), timing.interval());
    assertEquals(4, timing.executions());
    assertEquals(16.0, timing.executionsPerSecond());
    assertEquals(Duration.ofNanos(1200), timing.totalProcessingTime());
    assertEquals(Duration.ofNanos(300), timing.averageProcessingTime().get());
    assertEquals(Duration.ofNanos(550), timing.p99ProcessingTime().get());
  }

  @Test
  void idleIntervalsHaveNoAverageOrPercentile() {
    CheckPerformance idle = new CheckPerformance(Duration.ofSeconds(1), 0, Duration.ZERO);
    assertEquals(0.0, idle.executionsPerSecond());
    assertFalse(idle.averageProcessingTime().isPresent());
    assertFalse(idle.p99ProcessingTime().isPresent());
    CheckPerformance active = new CheckPerformance(Duration.ofSeconds(1), 1, Duration.ofMillis(1));
    assertFalse(active.p99ProcessingTime().isPresent());
  }

  @Test
  void rejectsInvalidMeasurements() {
    Duration second = Duration.ofSeconds(1);
    assertThrows(IllegalArgumentException.class, () -> new CheckPerformance(Duration.ZERO, 1, second));
    assertThrows(IllegalArgumentException.class, () -> new CheckPerformance(second, -1, second));
    assertThrows(IllegalArgumentException.class, () -> new CheckPerformance(second, 0, second));
    assertThrows(IllegalArgumentException.class, () -> new CheckPerformance(second, 0, Duration.ZERO, second));
    assertThrows(IllegalArgumentException.class, () -> new CheckPerformance(second, 1, second.negated()));
    assertThrows(IllegalArgumentException.class, () -> new CheckPerformance(second, 1, second, second.negated()));
  }
}
