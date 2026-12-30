/*
 * Copyright 2026 Intave
 *
 * This software is licensed under the PolyForm Perimeter License 1.0.0.
 * You may use this software for any purpose, except for providing to
 * others any product that competes with the software.
 *
 * A copy of the license is available at:
 *   https://polyformproject.org/licenses/perimeter/1.0.0/
 */

package ac.intave.access;

import ac.intave.access.check.Check;
import ac.intave.access.check.CheckAccess;
import ac.intave.access.check.CommandThresholds;
import ac.intave.access.check.UnknownCheckException;
import ac.intave.access.check.ViolationKey;
import ac.intave.access.cloud.CloudAccess;
import ac.intave.access.event.EventAccess;
import ac.intave.access.player.PlayerAccess;
import ac.intave.access.player.UnknownPlayerException;
import ac.intave.access.player.trust.TrustFactor;
import ac.intave.access.player.trust.TrustFactorResolver;

import java.io.PrintStream;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface IntaveAccess {
  String version();

  TrustFactor defaultTrustFactor();

  void setTrustFactorResolver(TrustFactorResolver resolver);

  void setDefaultTrustFactor(TrustFactor defaultTrustFactor);

  void subscribeOutputStream(PrintStream stream);

  void unsubscribeOutputStream(PrintStream stream);

  Set<UUID> trackedPlayerIds();

  PlayerAccess player(UUID playerId);

  default Optional<PlayerAccess> findPlayer(UUID playerId) {
    try {
      return Optional.of(player(playerId));
    } catch (UnknownPlayerException unknown) {
      return Optional.empty();
    }
  }

  EventAccess events();

  CloudAccess cloud();

  default boolean isCloudActive() {
    return cloud().isCloudActive();
  }

  default IntaveSnapshot snapshot() {
    return new IntaveSnapshot(this);
  }

  CheckAccess check(String checkName) throws UnknownCheckException;

  default CheckAccess check(Check check) {
    return check(check.typeName());
  }

  default Optional<CheckAccess> findCheck(String checkName) {
    try {
      return Optional.of(check(checkName));
    } catch (UnknownCheckException unknown) {
      return Optional.empty();
    }
  }

  default CommandThresholds thresholds(ViolationKey key) {
    return check(key.check()).thresholds(key.threshold());
  }

  default Map<Check, CheckAccess> checks() {
    Map<Check, CheckAccess> checks = new EnumMap<>(Check.class);
    for (Check check : Check.values()) {
      findCheck(check.typeName()).ifPresent(access -> checks.put(check, access));
    }
    return Collections.unmodifiableMap(checks);
  }

  default Map<UUID, Double> topViolations(ViolationKey key, int limit) {
    if (limit < 0) {
      throw new IllegalArgumentException("Limit must be non-negative");
    }
    if (limit == 0) {
      return Collections.emptyMap();
    }
    CheckAccess check = check(key.check());
    List<Map.Entry<UUID, Double>> levels = new ArrayList<>();
    for (UUID id : trackedPlayerIds()) {
      try {
        double level = check.violationLevelOf(id, key.threshold());
        if (Double.isFinite(level) && level > 0) {
          levels.add(new AbstractMap.SimpleImmutableEntry<>(id, level));
        }
      } catch (UnknownPlayerException disconnected) {
        // The player left after the host supplied the IDs.
      }
    }
    levels.sort(Map.Entry.<UUID, Double>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()));
    Map<UUID, Double> result = new LinkedHashMap<>();
    for (int i = 0; i < Math.min(limit, levels.size()); i++) {
      Map.Entry<UUID, Double> entry = levels.get(i);
      result.put(entry.getKey(), entry.getValue());
    }
    return Collections.unmodifiableMap(result);
  }

  void fallback(Object object);
}
