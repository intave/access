package de.jpx3.intave.access.cloud;

import de.jpx3.intave.access.check.Check;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;

public final class ViolationHistory {
  private final UUID playerId;
  private final List<ViolationHistorySession> sessions;

  ViolationHistory(UUID playerId, List<ViolationHistorySession> sessions) {
    this.playerId = playerId;
    List<ViolationHistorySession> copy = new ArrayList<>(sessions);
    copy.forEach(Objects::requireNonNull);
    this.sessions = Collections.unmodifiableList(copy);
  }

  public UUID playerId() {
    return playerId;
  }

  public List<ViolationHistorySession> sessions() {
    return sessions;
  }

  public long totalViolations() {
    return sessions.stream().mapToLong(ViolationHistorySession::totalViolations).sum();
  }

  public long totalViolations(Check check) {
    Objects.requireNonNull(check, "check");
    return sessions.stream().mapToLong(session -> session.totalViolations(check)).sum();
  }

  public Optional<ViolationTrend> trend(int sessionsPerWindow) {
    return trend(sessionsPerWindow, ViolationHistorySession::totalViolations);
  }

  public Optional<ViolationTrend> trend(Check check, int sessionsPerWindow) {
    Objects.requireNonNull(check, "check");
    return trend(sessionsPerWindow, session -> session.totalViolations(check));
  }

  private Optional<ViolationTrend> trend(int sessionsPerWindow, ToLongFunction<ViolationHistorySession> count) {
    if (sessionsPerWindow <= 0) {
      throw new IllegalArgumentException("Expected a positive number of sessions per window");
    }
    long required = 2L * sessionsPerWindow;
    List<ViolationHistorySession> eligible = sessions.stream()
      .filter(session -> session.stoppedAt().isPresent() && !session.activePlaytime().get().isZero())
      .sorted(Comparator.comparing(session -> session.startedAt().get(), Comparator.reverseOrder()))
      .limit(required)
      .collect(Collectors.toList());
    if (eligible.size() < required) {
      return Optional.empty();
    }
    return Optional.of(new ViolationTrend(
      eligible.subList(0, sessionsPerWindow),
      eligible.subList(sessionsPerWindow, eligible.size()),
      count
    ));
  }
}
