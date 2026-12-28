package de.jpx3.intave;

import de.jpx3.intave.access.IntaveAccess;
import de.jpx3.intave.access.IntaveColdException;
import de.jpx3.intave.access.check.Check;
import de.jpx3.intave.access.check.CheckAccess;
import de.jpx3.intave.access.player.PlayerAccess;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IntaveAccessorTest {
  @Test
  void onlyTheRegisteredHostCanClearAccess() {
    IntaveAccess host = mock(IntaveAccess.class);
    IntaveAccess other = mock(IntaveAccess.class);
    assertFalse(IntaveAccessor.loaded());
    assertFalse(IntaveAccessor.access().isPresent());
    assertThrows(IntaveColdException.class, IntaveAccessor::unsafeAccess);
    IntaveAccessor.register(host);
    try {
      assertThrows(IllegalStateException.class, () -> IntaveAccessor.register(other));
      IntaveAccessor.unregister(other);
      assertTrue(IntaveAccessor.loaded());
      assertSame(host, IntaveAccessor.access().get());
      assertSame(host, IntaveAccessor.unsafeAccess());
      assertSame(host, IntaveAccessor.weakAccess().get());
    } finally {
      IntaveAccessor.unregister(host);
    }
    assertFalse(IntaveAccessor.loaded());
    assertThrows(IntaveColdException.class, IntaveAccessor::weakAccess);
  }

  @Test
  void checkOperationsForwardThePlayerIdAndDefaultThreshold() {
    UUID playerId = UUID.randomUUID();
    CheckAccess check = mock(CheckAccess.class, CALLS_REAL_METHODS);
    when(check.violationLevelOf(playerId, "thresholds")).thenReturn(2.5);
    assertEquals(2.5, check.violationLevelOf(playerId));
    check.addViolationPoints(playerId, 4);
    verify(check).addViolationPoints(playerId, "thresholds", 4);
    check.resetViolationLevel(playerId);
    verify(check).resetViolationLevel(playerId, "thresholds");
  }

  @Test
  void playerOperationsKeepLegacyCheckNamesCompatible() {
    PlayerAccess player = mock(PlayerAccess.class, CALLS_REAL_METHODS);
    player.addViolationPoints(Check.fromName("physics"), 3);
    verify(player).addViolationPoints("Movement", "thresholds", 3);
    assertEquals("speed-limit.thresholds", Check.canonicalThreshold("clickspeedlimiter", null));
  }
}
