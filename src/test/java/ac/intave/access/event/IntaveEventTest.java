package ac.intave.access.event;

import ac.intave.access.check.Check;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class IntaveEventTest {
  @Test
  void violationPreservesDetailsAndDistinguishesInterruptionFromIgnoring() {
    UUID id = UUID.randomUUID();
    IntaveViolationEvent event = new IntaveViolationEvent(id, "physics", "moved", "  too fast ", 0.1, 0.3);
    assertEquals(id, event.playerId());
    assertEquals(Check.MOVEMENT, event.checkEnum());
    assertEquals("moved (too fast)", event.message());
    assertEquals("moved", event.compactMessage());
    assertEquals("  too fast ", event.details());
    assertEquals(0.2, event.addedViolationPoints());
    assertFalse(event.isCancelled());
    event.suggestReaction(IntaveViolationEvent.Reaction.INTERRUPT);
    assertTrue(event.isCancelled());
    event.setCancelled(true);
    assertEquals(IntaveViolationEvent.Reaction.IGNORE, event.reaction());
    event.setCancelled(false);
    assertEquals(IntaveViolationEvent.Reaction.INTERRUPT_AND_REPORT, event.reaction());
    assertThrows(NullPointerException.class, () -> event.suggestReaction(null));
  }

  @Test
  void commandReplacementAndCancellationAreIndependent() {
    IntaveCommandExecutionEvent event = new IntaveCommandExecutionEvent(
      UUID.randomUUID(), "kick Alice", "timer", "accelerated", "", 4.5, true);
    event.setCancelled(true);
    event.setCommand("warn Alice");
    assertTrue(event.isCancelled());
    assertEquals("warn Alice", event.command());
    assertTrue(event.delayedExecute());
    assertEquals(4.5, event.activationVL());
    assertThrows(NullPointerException.class, () -> event.setCommand(null));
  }
}
