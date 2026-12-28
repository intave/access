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

package de.jpx3.intave.access.check;

import de.jpx3.intave.access.player.UnknownPlayerException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface CheckAccess {
  String name();

  Check enumCheck();

  boolean enabled();

  default CheckSettings settings() {
    return CheckSettings.empty();
  }

  default Optional<CheckPerformance> performance() {
    return Optional.empty();
  }

  default CheckSnapshot snapshot() {
    return new CheckSnapshot(this);
  }

  default double violationLevelOf(UUID playerId) throws UnknownPlayerException {
    return violationLevelOf(playerId, Check.DEFAULT_THRESHOLD);
  }

  double violationLevelOf(UUID playerId, String threshold) throws UnknownPlayerException;

  default void addViolationPoints(UUID playerId, double amount) throws UnknownPlayerException {
    addViolationPoints(playerId, Check.DEFAULT_THRESHOLD, amount);
  }

  void addViolationPoints(UUID playerId, String threshold, double amount) throws UnknownPlayerException;

  default void resetViolationLevel(UUID playerId) throws UnknownPlayerException {
    resetViolationLevel(playerId, Check.DEFAULT_THRESHOLD);
  }

  void resetViolationLevel(UUID playerId, String threshold) throws UnknownPlayerException;

  default MitigationStrategy mitigationStrategy() {
    return MitigationStrategy.NOT_SUPPORTED;
  }

  default void setMitigationStrategy(MitigationStrategy mitigationStrategy) {
    throw new UnsupportedOperationException("Check " + name() + " does not support a mitigation strategy");
  }

  Map<Integer, List<String>> commandsOf(String threshold);

  default CommandThresholds thresholds() {
    return thresholds(Check.DEFAULT_THRESHOLD);
  }

  default CommandThresholds thresholds(String threshold) {
    return new CommandThresholds(commandsOf(threshold));
  }

  CheckStatisticsAccess statistics();
}
