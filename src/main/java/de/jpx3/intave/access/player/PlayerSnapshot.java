package de.jpx3.intave.access.player;

import de.jpx3.intave.access.check.ViolationKey;
import de.jpx3.intave.access.player.trust.TrustFactor;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class PlayerSnapshot {
  private final UUID id;
  private final String name;
  private final Instant joinedAt;
  private final Instant capturedAt;
  private final int protocolVersion;
  private final TrustFactor trustFactor;
  private final int clicksLastSecond;
  private final int latencyMillis;
  private final int jitterMillis;
  private final long packetsFromClient;
  private final long packetsToClient;
  private final Map<ViolationKey, Double> violationLevels;

  PlayerSnapshot(PlayerAccess player, Instant capturedAt) {
    this.id = player.id();
    this.name = player.name();
    this.joinedAt = player.joinedAt();
    this.capturedAt = capturedAt;
    this.protocolVersion = player.protocolVersion();
    this.trustFactor = player.trustFactor();
    this.clicksLastSecond = player.clicks().clicksLastSecond();
    PlayerConnection connection = player.connection();
    this.latencyMillis = connection.latency();
    this.jitterMillis = connection.latencyJitter();
    this.packetsFromClient = connection.packetSentByClient();
    this.packetsToClient = connection.packetSentToClient();
    this.violationLevels = Collections.unmodifiableMap(new LinkedHashMap<>(player.violationLevels()));
  }

  public UUID id() {
    return id;
  }

  public String name() {
    return name;
  }

  public Instant joinedAt() {
    return joinedAt;
  }

  public Instant capturedAt() {
    return capturedAt;
  }

  public Duration sessionDuration() {
    return Duration.between(joinedAt, capturedAt);
  }

  public int protocolVersion() {
    return protocolVersion;
  }

  public TrustFactor trustFactor() {
    return trustFactor;
  }

  public int clicksLastSecond() {
    return clicksLastSecond;
  }

  public int latencyMillis() {
    return latencyMillis;
  }

  public int jitterMillis() {
    return jitterMillis;
  }

  public long packetsFromClient() {
    return packetsFromClient;
  }

  public long packetsToClient() {
    return packetsToClient;
  }

  public Map<ViolationKey, Double> violationLevels() {
    return violationLevels;
  }

  public double violationLevel(ViolationKey key) {
    return violationLevels.getOrDefault(key, 0.0);
  }

  public PlayerActivity activitySince(PlayerSnapshot earlier) {
    return new PlayerActivity(earlier, this);
  }
}
