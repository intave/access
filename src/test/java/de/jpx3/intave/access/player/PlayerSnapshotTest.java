package de.jpx3.intave.access.player;

import de.jpx3.intave.access.check.Check;
import de.jpx3.intave.access.check.UnknownCheckException;
import de.jpx3.intave.access.check.ViolationKey;
import de.jpx3.intave.access.player.trust.TrustFactor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static de.jpx3.intave.access.check.ViolationKey.AUTOCLICKER_SPEED_LIMIT;
import static de.jpx3.intave.access.check.ViolationKey.HITBOX_REACH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlayerSnapshotTest {
  private final PlayerAccess player = mock(PlayerAccess.class, CALLS_REAL_METHODS);
  private final PlayerConnection connection = mock(PlayerConnection.class);
  private final Map<ViolationKey, Double> levels = new HashMap<>();
  private final Instant start = Instant.parse("2026-01-01T10:00:00Z");

  @BeforeEach
  void setup() {
    when(player.id()).thenReturn(UUID.randomUUID());
    when(player.name()).thenReturn("Alex");
    when(player.joinedAt()).thenReturn(start.minusSeconds(30));
    when(player.protocolVersion()).thenReturn(765);
    when(player.trustFactor()).thenReturn(TrustFactor.GREEN);
    when(player.connection()).thenReturn(connection);
    PlayerClicks clicks = mock(PlayerClicks.class);
    when(player.clicks()).thenReturn(clicks);
    when(clicks.clicksLastSecond()).thenReturn(7);
    when(player.violationLevels()).thenReturn(levels);
  }

  @Test
  void aliasesPreserveTheSpecificThresholdInsteadOfMergingLevels() {
    levels.put(AUTOCLICKER_SPEED_LIMIT, 12.5);
    levels.put(ViolationKey.of(Check.AUTOCLICKER), 1.0);
    assertEquals(12.5, player.violationLevel("ClickSpeedLimiter"));
    assertEquals(12.5, player.violationLevel(AUTOCLICKER_SPEED_LIMIT));
    assertEquals(1.0, player.violationLevel("ClickPatterns"));
    assertEquals(0.0, player.violationLevel(HITBOX_REACH));
    assertEquals(ViolationKey.of(Check.INTERACTION), ViolationKey.of("BreakSpeedLimiter", "break-speed.thresholds"));
    assertThrows(UnknownCheckException.class, () -> player.violationLevel("does-not-exist"));

    player.addViolationPoints(HITBOX_REACH, 2.5);
    verify(player).addViolationPoints("Hitbox", "applicable-thresholds.reach", 2.5);
    player.resetViolationLevel(HITBOX_REACH);
    verify(player).resetViolationLevel("Hitbox", "applicable-thresholds.reach");
  }

  @Test
  void capturesActivityIncludingNewLevelsResetsAndSubsecondPacketRates() {
    ViolationKey movement = ViolationKey.of(Check.MOVEMENT);
    ViolationKey timer = ViolationKey.of(Check.TIMER);
    levels.put(movement, 12.0);
    levels.put(HITBOX_REACH, 4.5);
    levels.put(timer, 1.0);
    when(connection.packetSentByClient()).thenReturn(10L, 15L);
    when(connection.packetSentToClient()).thenReturn(100L, 112L);
    when(connection.latency()).thenReturn(30, 70);
    when(connection.latencyJitter()).thenReturn(4, 8);
    PlayerSnapshot before = new PlayerSnapshot(player, start);
    levels.remove(movement);
    levels.put(HITBOX_REACH, 7.0);
    levels.put(AUTOCLICKER_SPEED_LIMIT, 3.0);
    PlayerSnapshot after = new PlayerSnapshot(player, start.plusMillis(500));

    assertEquals("Alex", before.name());
    assertEquals(Duration.ofSeconds(30), before.sessionDuration());
    assertEquals(765, before.protocolVersion());
    assertEquals(TrustFactor.GREEN, before.trustFactor());
    assertEquals(7, before.clicksLastSecond());
    assertEquals(30, before.latencyMillis());
    assertEquals(4, before.jitterMillis());
    assertEquals(4.5, before.violationLevel(HITBOX_REACH));
    assertEquals(0.0, after.violationLevel(movement));
    assertThrows(UnsupportedOperationException.class, () -> before.violationLevels().clear());

    PlayerActivity activity = after.activitySince(before);
    assertEquals(Duration.ofMillis(500), activity.elapsed());
    assertEquals(10.0, activity.packetsFromClientPerSecond());
    assertEquals(24.0, activity.packetsToClientPerSecond());
    assertEquals(-12.0, activity.violationChanges().get(movement));
    assertEquals(2.5, activity.violationChanges().get(HITBOX_REACH));
    assertEquals(3.0, activity.violationChanges().get(AUTOCLICKER_SPEED_LIMIT));
    assertFalse(activity.violationChanges().containsKey(timer));
    assertThrows(UnsupportedOperationException.class, () -> activity.violationChanges().clear());
  }

  @Test
  void rejectsUnrelatedSamplesAndCounterResets() {
    when(connection.packetSentByClient()).thenReturn(50L, 2L);
    PlayerSnapshot first = new PlayerSnapshot(player, start);
    PlayerSnapshot reset = new PlayerSnapshot(player, start.plusSeconds(1));
    assertThrows(IllegalArgumentException.class, () -> first.activitySince(first));
    assertThrows(IllegalArgumentException.class, () -> first.activitySince(reset));
    assertThrows(IllegalArgumentException.class, () -> reset.activitySince(first));

    when(player.joinedAt()).thenReturn(start.plusSeconds(2));
    PlayerSnapshot rejoined = new PlayerSnapshot(player, start.plusSeconds(3));
    assertThrows(IllegalArgumentException.class, () -> rejoined.activitySince(reset));
    when(player.id()).thenReturn(UUID.randomUUID());
    PlayerSnapshot another = new PlayerSnapshot(player, start.plusSeconds(4));
    assertThrows(IllegalArgumentException.class, () -> another.activitySince(rejoined));
  }
}
