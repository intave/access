package ac.intave.access.event;

/**
 * Handlers run on the thread that raised the event, which may be different for each player.
 * Legacy listeners run first. Access handlers see their decisions and can change the outcome
 * until dispatch returns. Handler registration changes take effect on subsequent dispatches.
 * Unregister listeners on shutdown.
 *
 * <pre>{@code
 * class Listener {
 *   @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
 *   public void onViolation(IntaveViolationEvent event) {
 *     System.out.println(event.playerId() + " " + event.message());
 *   }
 * }
 * Listener listener = new Listener();
 * IntaveAccessor.unsafeAccess().events().register(listener);
 * }</pre>
 */
public interface EventAccess {
  /**
   * Registers declared and inherited public handlers once per listener instance.
   * Declared handlers may have any visibility. A handler receives all matching subtypes.
   * Each handler must be a non-static void method taking one IntaveEvent or subtype.
   *
   * @throws IllegalArgumentException if the listener has no handlers or any handler is invalid
   */
  void register(Object listener);

  void unregister(Object listener);
}
