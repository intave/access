package ac.intave.access;

import ac.intave.access.check.Check;
import ac.intave.access.check.CheckAccess;
import ac.intave.access.check.CheckPerformance;
import ac.intave.access.check.CheckSettings;
import ac.intave.access.check.CheckSnapshot;
import ac.intave.access.check.CheckStatisticsAccess;
import ac.intave.access.check.MitigationStrategy;
import ac.intave.access.check.UnknownCheckException;
import ac.intave.access.check.ViolationKey;
import ac.intave.access.cloud.CloudAccess;
import ac.intave.access.player.UnknownPlayerException;
import ac.intave.access.player.trust.TrustFactor;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class IntaveAccessTest {
  private final IntaveAccess host = mock(IntaveAccess.class, CALLS_REAL_METHODS);

  @Test
  void optionalLookupsDistinguishAbsenceFromAnInternalError() {
    UUID id = UUID.randomUUID();
    when(host.player(id)).thenThrow(new UnknownPlayerException()).thenThrow(new IntaveInternalException());
    when(host.check("custom")).thenThrow(new UnknownCheckException()).thenThrow(new IntaveInternalException());
    assertFalse(host.findPlayer(id).isPresent());
    assertFalse(host.findCheck("custom").isPresent());
    assertThrows(IntaveInternalException.class, () -> host.findPlayer(id));
    assertThrows(IntaveInternalException.class, () -> host.findCheck("custom"));
  }

  @Test
  void resolvesLegacyNamesAndPreviewsTheMatchingThreshold() {
    for (Check check : Check.values()) {
      assertSame(check, Check.fromName(check.key()));
      for (String alias : check.legacyNames()) {
        assertSame(check, Check.fromName(alias));
      }
    }
    ViolationKey key = ViolationKey.of("ClickSpeedLimiter");
    assertEquals(ViolationKey.AUTOCLICKER_SPEED_LIMIT, key);
    assertSame(Check.Category.COMBAT, key.check().category());
    CheckAccess autoclicker = mock(CheckAccess.class, CALLS_REAL_METHODS);
    when(host.check("Autoclicker")).thenReturn(autoclicker);
    when(autoclicker.commandsOf("speed-limit.thresholds"))
      .thenReturn(Collections.singletonMap(20, Collections.singletonList("notify")));
    assertEquals(2.5, host.thresholds(key).pointsUntilNext(17.5).getAsDouble());
  }

  @Test
  @SuppressWarnings("deprecation")
  void spearSwapBelongsToMacroAndRetainsItsLegacyKey() {
    assertSame(Check.MACRO, Check.fromName("mAcRo"));
    assertEquals("Macro", Check.MACRO.typeName());
    assertSame(Check.Category.COMBAT, Check.MACRO.category());
    ViolationKey key = ViolationKey.of(Check.MACRO);
    assertEquals(key, ViolationKey.MACRO_SPEAR_SWAP);
    assertSame(ViolationKey.MACRO_SPEAR_SWAP, ViolationKey.AUTOCLICKER_SPEAR_SWAP);
    assertEquals(key, ViolationKey.of(Check.AUTOCLICKER, "spear-swap.thresholds"));
    assertEquals(key, ViolationKey.of("Macro", "spear-swap.thresholds"));
    assertEquals("macro", Check.canonicalKey("Autoclicker", "spear-swap.thresholds"));
    assertEquals(Check.AUTOCLICKER, ViolationKey.of("autoclicker").check());
  }

  @Test
  @SuppressWarnings("deprecation")
  void velocityStatisticsBelongToMacroAndRetainTheLegacyTimerKey() {
    ViolationKey key = ViolationKey.MACRO_STATISTICS;
    assertSame(Check.MACRO, key.check());
    assertEquals("statistics", key.threshold());
    assertSame(key, ViolationKey.TIMER_STATISTICS);
    assertEquals(key, ViolationKey.of(Check.TIMER, "statistics"));
    assertEquals(key, ViolationKey.of("Timer", "Statistics"));
    assertEquals(key, ViolationKey.of("Macro", "statistics"));
    assertEquals("macro", Check.canonicalKey("timer", "statistics"));
    assertNotEquals(key, ViolationKey.MACRO_SPEAR_SWAP);
    assertSame(Check.TIMER, ViolationKey.of(Check.TIMER).check());
    assertSame(Check.TIMER, ViolationKey.TIMER_MICROBLINK.check());
  }

  @Test
  void ranksOneThresholdWithStableTiesAndSkipsDisconnectedPlayers() {
    UUID first = new UUID(0, 1);
    UUID second = new UUID(0, 2);
    UUID highest = new UUID(0, 3);
    UUID disconnected = new UUID(0, 4);
    UUID clean = new UUID(0, 5);
    when(host.trackedPlayerIds()).thenReturn(new LinkedHashSet<>(Arrays.asList(second, clean, disconnected, first, highest)));
    CheckAccess hitbox = mock(CheckAccess.class);
    when(host.check("Hitbox")).thenReturn(hitbox);
    ViolationKey reach = ViolationKey.HITBOX_REACH;
    when(hitbox.violationLevelOf(first, reach.threshold())).thenReturn(2.5);
    when(hitbox.violationLevelOf(second, reach.threshold())).thenReturn(2.5);
    when(hitbox.violationLevelOf(highest, reach.threshold())).thenReturn(8.0);
    when(hitbox.violationLevelOf(disconnected, reach.threshold())).thenThrow(new UnknownPlayerException());
    Map<UUID, Double> top = host.topViolations(reach, 2);
    assertEquals(Arrays.asList(highest, first), new ArrayList<>(top.keySet()));
    assertEquals(2.5, top.get(first));
    assertEquals(3, host.topViolations(reach, 10).size());
    assertThrows(UnsupportedOperationException.class, top::clear);
    assertTrue(host.topViolations(reach, 0).isEmpty());
    assertThrows(IllegalArgumentException.class, () -> host.topViolations(reach, -1));
  }

  @Test
  void snapshotsDisabledChecksAndMissingStatisticsWithoutInventingValues() {
    AtomicBoolean connected = new AtomicBoolean(true);
    when(host.cloud()).thenReturn(new CloudAccess(connected::get, id -> {
      throw new AssertionError("Capturing Intave state must not request history");
    }));
    when(host.version()).thenReturn("15.0.0");
    when(host.trackedPlayerIds()).thenReturn(Collections.singleton(UUID.randomUUID()));
    when(host.defaultTrustFactor()).thenReturn(TrustFactor.ORANGE);
    when(host.check(anyString())).thenThrow(new UnknownCheckException());

    CheckAccess movement = mock(CheckAccess.class, CALLS_REAL_METHODS);
    CheckAccess filter = mock(CheckAccess.class, CALLS_REAL_METHODS);
    doReturn(movement).when(host).check("Movement");
    doReturn(filter).when(host).check("Filter");
    when(movement.enumCheck()).thenReturn(Check.MOVEMENT);
    when(filter.enumCheck()).thenReturn(Check.FILTER);
    when(movement.enabled()).thenReturn(true, false);
    when(movement.mitigationStrategy()).thenReturn(MitigationStrategy.CAREFUL);
    CheckSettings settings = new CheckSettings(Collections.singletonMap("high-tolerance", true));
    CheckPerformance timing = new CheckPerformance(Duration.ofSeconds(2), 80, Duration.ofMillis(4));
    when(movement.settings()).thenReturn(settings, CheckSettings.empty());
    when(movement.performance()).thenReturn(Optional.of(timing)).thenReturn(Optional.empty());
    CheckStatisticsAccess stats = mock(CheckStatisticsAccess.class, CALLS_REAL_METHODS);
    assertFalse(stats.violationsPerProcess().isPresent());
    when(stats.totalProcesses()).thenReturn(200L);
    when(stats.totalViolations()).thenReturn(5L, 10L);
    when(movement.statistics()).thenReturn(stats);

    IntaveSnapshot snapshot = host.snapshot();
    connected.set(false);
    assertFalse(host.isCloudActive());
    assertTrue(snapshot.isCloudActive());
    assertEquals("15.0.0", snapshot.version());
    assertEquals(1, snapshot.trackedPlayerCount());
    assertEquals(TrustFactor.ORANGE, snapshot.defaultTrustFactor());
    assertEquals(2, snapshot.checks().size());
    assertFalse(snapshot.checks().get(Check.FILTER).enabled());
    assertFalse(snapshot.checks().get(Check.FILTER).statistics().isPresent());
    assertTrue(snapshot.checks().get(Check.FILTER).settings().values().isEmpty());
    assertFalse(snapshot.checks().get(Check.FILTER).performance().isPresent());
    CheckSnapshot captured = snapshot.checks().get(Check.MOVEMENT);
    assertTrue(captured.enabled());
    assertEquals(MitigationStrategy.CAREFUL, captured.mitigationStrategy());
    assertTrue(movement.settings().values().isEmpty());
    assertFalse(movement.performance().isPresent());
    assertTrue(captured.settings().get("high-tolerance", Boolean.class).get());
    assertEquals(40.0, captured.performance().get().executionsPerSecond());
    assertEquals(10, stats.totalViolations());
    assertEquals(0.025, captured.statistics().get().violationsPerProcess().getAsDouble());
    assertThrows(UnsupportedOperationException.class, () -> snapshot.checks().clear());
  }
}
