package de.jpx3.intave.access.check;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CommandThresholdsTest {
  @Test
  void previewsEveryCrossedLevelInAscendingOrderWithoutRepeatingTheStartingLevel() {
    CheckAccess check = mock(CheckAccess.class, CALLS_REAL_METHODS);
    Map<Integer, List<String>> commands = new LinkedHashMap<>();
    commands.put(50, Arrays.asList("log", "notify"));
    commands.put(20, Collections.singletonList("notify"));
    commands.put(30, Collections.emptyList());
    when(check.commandsOf("thresholds")).thenReturn(commands);
    CommandThresholds thresholds = check.thresholds();

    assertEquals(20, thresholds.nextLevel(19.75).getAsInt());
    assertEquals(0.25, thresholds.pointsUntilNext(19.75).getAsDouble());
    assertEquals(50, thresholds.nextLevel(20).getAsInt());
    assertFalse(thresholds.pointsUntilNext(50).isPresent());
    assertEquals(Arrays.asList("notify", "log", "notify"), thresholds.commandsBetween(19.75, 50));
    assertEquals(Arrays.asList("log", "notify"), thresholds.commandsBetween(20, 50.1));
    assertTrue(thresholds.commandsBetween(20, 49.99).isEmpty());
    assertTrue(thresholds.commandsBetween(60, 10).isEmpty());
    assertThrows(IllegalArgumentException.class, () -> thresholds.nextLevel(Double.NaN));
    assertThrows(IllegalArgumentException.class, () -> thresholds.commandsBetween(0, -1));
  }

  @Test
  void customThresholdsAreDetachedFromTheHostConfiguration() {
    CheckAccess check = mock(CheckAccess.class, CALLS_REAL_METHODS);
    String reach = ViolationKey.HITBOX_REACH.threshold();
    Map<Integer, List<String>> commands = new LinkedHashMap<>();
    List<String> lines = new ArrayList<>();
    lines.add("alert {player}");
    commands.put(50, lines);
    when(check.commandsOf(reach)).thenReturn(commands);
    CommandThresholds thresholds = check.thresholds(reach);
    commands.clear();
    lines.clear();

    assertEquals(Collections.singletonList("alert {player}"), thresholds.commandsBetween(0, 50));
    assertThrows(UnsupportedOperationException.class, () -> thresholds.commands().clear());
    assertThrows(UnsupportedOperationException.class, () -> thresholds.commands().get(50).clear());
    assertThrows(UnsupportedOperationException.class, () -> thresholds.commandsBetween(0, 50).clear());
  }
}
