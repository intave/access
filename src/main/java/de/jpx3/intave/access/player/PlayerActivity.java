package de.jpx3.intave.access.player;

import de.jpx3.intave.access.check.ViolationKey;

import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class PlayerActivity {
  private final Duration elapsed;
  private final long packetsFromClient;
  private final long packetsToClient;
  private final Map<ViolationKey, Double> violationChanges;

  PlayerActivity(PlayerSnapshot earlier, PlayerSnapshot later) {
    if (!earlier.id().equals(later.id()) || !earlier.joinedAt().equals(later.joinedAt())) {
      throw new IllegalArgumentException("Snapshots belong to different player sessions");
    }
    if (!earlier.capturedAt().isBefore(later.capturedAt())) {
      throw new IllegalArgumentException("Snapshots must be in strictly increasing time order");
    }
    elapsed = Duration.between(earlier.capturedAt(), later.capturedAt());
    packetsFromClient = later.packetsFromClient() - earlier.packetsFromClient();
    packetsToClient = later.packetsToClient() - earlier.packetsToClient();
    if (packetsFromClient < 0 || packetsToClient < 0) {
      throw new IllegalArgumentException("Packet counters were reset between snapshots");
    }

    Map<ViolationKey, Double> changes = new LinkedHashMap<>(later.violationLevels());
    earlier.violationLevels().forEach((key, level) -> changes.merge(key, -level, Double::sum));
    changes.values().removeIf(change -> change == 0.0);
    violationChanges = Collections.unmodifiableMap(changes);
  }

  public Duration elapsed() {
    return elapsed;
  }

  public long packetsFromClient() {
    return packetsFromClient;
  }

  public long packetsToClient() {
    return packetsToClient;
  }

  public double packetsFromClientPerSecond() {
    return packetsFromClient / elapsedSeconds();
  }

  public double packetsToClientPerSecond() {
    return packetsToClient / elapsedSeconds();
  }

  private double elapsedSeconds() {
    return elapsed.getSeconds() + elapsed.getNano() / 1_000_000_000.0;
  }

  public Map<ViolationKey, Double> violationChanges() {
    return violationChanges;
  }
}
