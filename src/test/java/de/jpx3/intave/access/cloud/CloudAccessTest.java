package de.jpx3.intave.access.cloud;

import de.jpx3.intave.access.check.Check;
import de.jpx3.intave.access.player.UnknownPlayerException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static de.jpx3.intave.access.cloud.CloudCapability.PLAYTIME_HISTORY;
import static de.jpx3.intave.access.cloud.CloudCapability.VIOLATION_HISTORY;
import static org.junit.jupiter.api.Assertions.*;

class CloudAccessTest {
  private final UUID playerId = UUID.randomUUID();
  private final Instant start = Instant.parse("2026-01-01T10:00:00Z");

  private Throwable failureOf(CompletableFuture<?> request) {
    return assertThrows(CompletionException.class, request::join).getCause();
  }

  @Test
  void inactiveCloudSkipsTheRequestAndIsDistinctFromAnEmptyHistory() {
    AtomicBoolean connected = new AtomicBoolean();
    AtomicInteger requests = new AtomicInteger();
    CloudAccess cloud = new CloudAccess(connected::get, id -> {
      requests.incrementAndGet();
      assertEquals(playerId, id);
      return CompletableFuture.completedFuture(Collections.emptyList());
    });

    assertFalse(cloud.isCloudActive());
    assertTrue(cloud.capabilities().isEmpty());
    assertFalse(cloud.supports(VIOLATION_HISTORY));
    CompletableFuture<ViolationHistory> offline = cloud.violationHistory(playerId);
    assertTrue(offline.isCompletedExceptionally());
    assertInstanceOf(CloudUnavailableException.class, failureOf(offline));
    assertEquals(0, requests.get());

    connected.set(true);
    assertTrue(cloud.isCloudActive());
    assertEquals(Collections.singleton(VIOLATION_HISTORY), cloud.capabilities());
    assertFalse(cloud.supports(PLAYTIME_HISTORY));
    CompletableFuture<PlaytimeHistory> unsupported = cloud.playtimeHistory(playerId);
    assertInstanceOf(UnsupportedOperationException.class, failureOf(unsupported));
    ViolationHistory empty = cloud.violationHistory(playerId).join();
    assertEquals(playerId, empty.playerId());
    assertTrue(empty.sessions().isEmpty());
    assertEquals(0, empty.totalViolations());
    assertEquals(1, requests.get());
  }

  @Test
  void checksCapabilitiesOnEachRequestAndSkipsUnsupportedRequests() {
    AtomicBoolean connected = new AtomicBoolean(true);
    Set<CloudCapability> supported = EnumSet.of(PLAYTIME_HISTORY);
    CloudAccess cloud = new CloudAccess(connected::get, supported::contains,
      id -> fail("Violation history is unsupported"),
      id -> fail("Playtime history is unavailable"));

    Set<CloudCapability> snapshot = cloud.capabilities();
    assertTrue(cloud.supports(PLAYTIME_HISTORY));
    assertFalse(cloud.supports(VIOLATION_HISTORY));
    CompletableFuture<ViolationHistory> rejected = cloud.violationHistory(playerId);
    assertInstanceOf(UnsupportedOperationException.class, failureOf(rejected));

    supported.clear();
    assertTrue(cloud.capabilities().isEmpty());
    assertEquals(Collections.singleton(PLAYTIME_HISTORY), snapshot);
    assertThrows(UnsupportedOperationException.class, snapshot::clear);
    CompletableFuture<PlaytimeHistory> unsupported = cloud.playtimeHistory(playerId);
    assertInstanceOf(UnsupportedOperationException.class, failureOf(unsupported));

    connected.set(false);
    CompletableFuture<PlaytimeHistory> offline = cloud.playtimeHistory(playerId);
    assertInstanceOf(CloudUnavailableException.class, failureOf(offline));
  }

  @Test
  void reportsDailyPlaytimeInDateOrderAndTotalsOnlyReturnedDates() {
    CompletableFuture<Map<LocalDate, Playtime>> response = new CompletableFuture<>();
    CloudAccess cloud = new CloudAccess(() -> true, capability -> true,
      id -> fail("Playtime should not require violation data"), id -> {
        assertEquals(playerId, id);
        return response;
      });
    CompletableFuture<PlaytimeHistory> pending = cloud.playtimeHistory(playerId);
    assertFalse(pending.isDone());
    LocalDate first = LocalDate.of(2026, 1, 1);
    Map<LocalDate, Playtime> days = new HashMap<>();
    days.put(first.plusDays(2), new Playtime(19, 20));
    days.put(first, new Playtime(41, 5));
    response.complete(days);
    days.clear();

    PlaytimeHistory history = pending.join();
    assertEquals(playerId, history.playerId());
    assertEquals(Arrays.asList(first, first.plusDays(2)), new ArrayList<>(history.days().keySet()));
    assertEquals(Duration.ofMillis(2050), history.days().get(first).active());
    assertEquals(Duration.ofMillis(250), history.days().get(first).passive());
    assertEquals(Duration.ofSeconds(3), history.totals().active());
    assertEquals(Duration.ofMillis(1250), history.totals().passive());
    assertEquals(Duration.ofMillis(4250), history.totals().total());
    assertThrows(UnsupportedOperationException.class, () -> history.days().clear());
    assertThrows(IllegalArgumentException.class, () -> new Playtime(-1, 0));
    assertThrows(IllegalArgumentException.class, () -> new Playtime(0, -1));
  }

  @Test
  void playtimeFailuresRemainDistinctFromNoReturnedDays() {
    CompletableFuture<Map<LocalDate, Playtime>> response = new CompletableFuture<>();
    CloudAccess cloud = new CloudAccess(() -> true, capability -> true, id -> fail(),
      id -> id.equals(playerId) ? response : CompletableFuture.completedFuture(Collections.emptyMap()));
    PlaytimeHistory empty = cloud.playtimeHistory(UUID.randomUUID()).join();
    assertTrue(empty.days().isEmpty());
    assertEquals(Duration.ZERO, empty.totals().total());
    CompletableFuture<PlaytimeHistory> pending = cloud.playtimeHistory(playerId);
    TimeoutException timeout = new TimeoutException();
    response.completeExceptionally(timeout);
    assertSame(timeout, failureOf(pending));
  }

  @Test
  void groupsCountsAcrossSessionsWithoutLosingLegacyOrUnknownCheckNames() {
    CompletableFuture<List<ViolationHistorySession>> response = new CompletableFuture<>();
    CloudAccess cloud = new CloudAccess(() -> true, id -> response);
    CompletableFuture<ViolationHistory> request = cloud.violationHistory(playerId);
    assertFalse(request.isDone());

    List<ViolationAggregate> rows = new ArrayList<>();
    rows.add(new ViolationAggregate("Movement", "Unexpected movement", 3));
    rows.add(new ViolationAggregate("FutureCheck", "New detection", 2));
    ViolationHistorySession current = new ViolationHistorySession(start, null, 41, 9, 2, rows);
    ViolationHistorySession legacy = new ViolationHistorySession(Arrays.asList(
      new ViolationAggregate("physics", "Old detection", 4),
      new ViolationAggregate("hitbox", "Missed hit", 1)
    ));
    List<ViolationHistorySession> sessions = new ArrayList<>(Arrays.asList(current, legacy));
    response.complete(sessions);
    rows.clear();
    sessions.clear();

    ViolationHistory history = request.join();
    assertEquals(Arrays.asList(current, legacy), history.sessions());
    assertEquals(10, history.totalViolations());
    assertEquals(7, history.totalViolations(Check.MOVEMENT));
    assertEquals(1, history.totalViolations(Check.HITBOX));
    assertEquals(0, history.totalViolations(Check.TIMER));
    assertEquals(5, current.totalViolations());
    assertEquals("FutureCheck", current.violations().get(1).checkName());
    assertFalse(current.violations().get(1).check().isPresent());
    assertEquals("Old detection", legacy.violations().get(0).message());
    assertEquals(Check.MOVEMENT, legacy.violations().get(0).check().get());
    assertThrows(UnsupportedOperationException.class, () -> history.sessions().clear());
    assertThrows(UnsupportedOperationException.class, () -> current.violations().clear());

    assertTrue(current.ongoing());
    assertEquals(start, current.startedAt().get());
    assertFalse(current.stoppedAt().isPresent());
    assertEquals(2, current.joins().getAsInt());
    assertEquals(Duration.ofMillis(2050), current.activePlaytime().get());
    assertEquals(Duration.ofMillis(450), current.passivePlaytime().get());
    assertEquals(Duration.ofMillis(2500), current.playtime().get());
    assertFalse(legacy.ongoing());
    assertFalse(legacy.startedAt().isPresent());
    assertFalse(legacy.joins().isPresent());
    assertFalse(legacy.playtime().isPresent());
  }

  @Test
  void playtimeExcludesTimeBetweenConnections() {
    Instant end = start.plusSeconds(600);
    ViolationHistorySession session = new ViolationHistorySession(start, end, 1000, 200, 3, Collections.emptyList());
    assertFalse(session.ongoing());
    assertEquals(end, session.stoppedAt().get());
    assertEquals(Duration.ofMinutes(1), session.playtime().get());
  }

  @Test
  void synchronousRejectionAndLateFailureBothReachTheCaller() {
    UnknownPlayerException missing = new UnknownPlayerException();
    CloudAccess rejected = new CloudAccess(() -> true, id -> {
      throw missing;
    });
    CompletableFuture<ViolationHistory> result = rejected.violationHistory(playerId);
    assertSame(missing, failureOf(result));

    CompletableFuture<List<ViolationHistorySession>> response = new CompletableFuture<>();
    CloudAccess connected = new CloudAccess(() -> true, id -> response);
    CompletableFuture<ViolationHistory> pending = connected.violationHistory(playerId);
    TimeoutException timeout = new TimeoutException();
    response.completeExceptionally(timeout);
    assertSame(timeout, failureOf(pending));
  }
}
