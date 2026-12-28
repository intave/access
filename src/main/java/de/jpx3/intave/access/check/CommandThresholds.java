package de.jpx3.intave.access.check;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.TreeMap;

public final class CommandThresholds {
  private final NavigableMap<Integer, List<String>> commands;

  public CommandThresholds(Map<Integer, List<String>> commands) {
    NavigableMap<Integer, List<String>> copy = new TreeMap<>();
    commands.forEach((level, lines) -> {
      if (!lines.isEmpty()) {
        copy.put(level, Collections.unmodifiableList(new ArrayList<>(lines)));
      }
    });
    this.commands = Collections.unmodifiableNavigableMap(copy);
  }

  public NavigableMap<Integer, List<String>> commands() {
    return commands;
  }

  public OptionalInt nextLevel(double currentLevel) {
    Integer next = commands.higherKey(wholePoints(currentLevel));
    return next == null ? OptionalInt.empty() : OptionalInt.of(next);
  }

  public OptionalDouble pointsUntilNext(double currentLevel) {
    OptionalInt next = nextLevel(currentLevel);
    if (!next.isPresent()) {
      return OptionalDouble.empty();
    }
    return OptionalDouble.of(next.getAsInt() - currentLevel);
  }

  public List<String> commandsBetween(double oldLevel, double newLevel) {
    int from = wholePoints(oldLevel);
    int to = wholePoints(newLevel);
    if (to <= from) {
      return Collections.emptyList();
    }
    List<String> result = new ArrayList<>();
    for (List<String> lines : commands.subMap(from, false, to, true).values()) {
      result.addAll(lines);
    }
    return Collections.unmodifiableList(result);
  }

  private static int wholePoints(double level) {
    if (!Double.isFinite(level) || level < 0) {
      throw new IllegalArgumentException("Expected a finite non-negative violation level");
    }
    return (int) level;
  }
}
