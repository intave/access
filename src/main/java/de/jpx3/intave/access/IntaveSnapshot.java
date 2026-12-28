package de.jpx3.intave.access;

import de.jpx3.intave.access.check.Check;
import de.jpx3.intave.access.check.CheckSnapshot;
import de.jpx3.intave.access.player.trust.TrustFactor;

import java.time.Instant;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public final class IntaveSnapshot {
  private final Instant capturedAt;
  private final String version;
  private final boolean cloudActive;
  private final int trackedPlayerCount;
  private final TrustFactor defaultTrustFactor;
  private final Map<Check, CheckSnapshot> checks;

  IntaveSnapshot(IntaveAccess access) {
    capturedAt = Instant.now();
    version = access.version();
    cloudActive = access.isCloudActive();
    trackedPlayerCount = access.trackedPlayerIds().size();
    defaultTrustFactor = access.defaultTrustFactor();

    Map<Check, CheckSnapshot> snapshots = new EnumMap<>(Check.class);
    access.checks().forEach((check, live) -> snapshots.put(check, live.snapshot()));
    checks = Collections.unmodifiableMap(snapshots);
  }

  public Instant capturedAt() {
    return capturedAt;
  }

  public String version() {
    return version;
  }

  public boolean isCloudActive() {
    return cloudActive;
  }

  public int trackedPlayerCount() {
    return trackedPlayerCount;
  }

  public TrustFactor defaultTrustFactor() {
    return defaultTrustFactor;
  }

  public Map<Check, CheckSnapshot> checks() {
    return checks;
  }
}
