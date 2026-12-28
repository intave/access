package de.jpx3.intave.access.player;

import de.jpx3.intave.access.check.Check;
import de.jpx3.intave.access.check.ViolationKey;
import de.jpx3.intave.access.player.trust.TrustFactor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public interface PlayerAccess {
  UUID id();

  String name();

  Instant joinedAt();

  int protocolVersion();

  default PlayerSnapshot snapshot() {
    return new PlayerSnapshot(this, Instant.now());
  }

  Map<ViolationKey, Double> violationLevels();

  default double violationLevel(ViolationKey key) {
    return violationLevel(key.check(), key.threshold());
  }

  default double violationLevel(Check check) {
    return violationLevel(check, Check.DEFAULT_THRESHOLD);
  }

  default double violationLevel(String check) {
    return violationLevel(check, Check.DEFAULT_THRESHOLD);
  }

  default double violationLevel(Check check, String threshold) {
    return violationLevel(check.typeName(), threshold);
  }

  default double violationLevel(String check, String threshold) {
    return violationLevels().getOrDefault(ViolationKey.of(check, threshold), 0.0);
  }

  default void addViolationPoints(ViolationKey key, double amount) {
    addViolationPoints(key.check(), key.threshold(), amount);
  }

  default void addViolationPoints(Check check, double amount) {
    addViolationPoints(check, Check.DEFAULT_THRESHOLD, amount);
  }

  default void addViolationPoints(String check, double amount) {
    addViolationPoints(check, Check.DEFAULT_THRESHOLD, amount);
  }

  default void addViolationPoints(Check check, String threshold, double amount) {
    addViolationPoints(check.typeName(), threshold, amount);
  }

  void addViolationPoints(String check, String threshold, double amount);

  default void resetViolationLevel(ViolationKey key) {
    resetViolationLevel(key.check(), key.threshold());
  }

  default void resetViolationLevel(Check check) {
    resetViolationLevel(check, Check.DEFAULT_THRESHOLD);
  }

  default void resetViolationLevel(String check) {
    resetViolationLevel(check, Check.DEFAULT_THRESHOLD);
  }

  default void resetViolationLevel(Check check, String threshold) {
    resetViolationLevel(check.typeName(), threshold);
  }

  void resetViolationLevel(String check, String threshold);

  TrustFactor trustFactor();

  @Deprecated
  void setTrustFactor(TrustFactor factor);

  PlayerClicks clicks();

  PlayerConnection connection();
}
