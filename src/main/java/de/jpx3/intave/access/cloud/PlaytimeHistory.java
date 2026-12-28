package de.jpx3.intave.access.cloud;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;

public final class PlaytimeHistory {
  private final UUID playerId;
  private final NavigableMap<LocalDate, Playtime> days;
  private final Playtime totals;

  PlaytimeHistory(UUID playerId, Map<LocalDate, Playtime> days) {
    this.playerId = playerId;
    NavigableMap<LocalDate, Playtime> copy = new TreeMap<>();
    days.forEach((date, playtime) -> copy.put(date, Objects.requireNonNull(playtime, "playtime")));
    this.days = Collections.unmodifiableNavigableMap(copy);
    this.totals = copy.values().stream().reduce(new Playtime(0, 0), Playtime::plus);
  }

  public UUID playerId() {
    return playerId;
  }

  public NavigableMap<LocalDate, Playtime> days() {
    return days;
  }

  public Playtime totals() {
    return totals;
  }
}
