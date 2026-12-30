package ac.intave.access.event;

import ac.intave.access.check.Check;

import java.util.Objects;
import java.util.UUID;

public final class IntaveViolationEvent extends IntaveEvent implements Cancellable {
  public enum Reaction {
    /** Ignore the violation entirely. */
    IGNORE,
    /** Allow prevention above its threshold without adding violation points or reporting. */
    INTERRUPT,
    /** Apply normal reporting and prevention rules. */
    INTERRUPT_AND_REPORT
  }

  private final String checkName;
  private final String message;
  private final String details;
  private final double before;
  private final double after;
  private Reaction reaction = Reaction.INTERRUPT_AND_REPORT;

  public IntaveViolationEvent(UUID playerId, String checkName, String message, String details, double before, double after) {
    super(playerId);
    this.checkName = checkName;
    this.message = message;
    this.details = details;
    this.before = before;
    this.after = after;
  }

  public String checkName() {
    return checkName;
  }

  public Check checkEnum() {
    return Check.fromName(checkName);
  }

  public String compactMessage() {
    return message;
  }

  public String message() {
    return details.isEmpty() ? message : message + " (" + details.trim() + ")";
  }

  public String details() {
    return details;
  }

  public double violationLevelBeforeViolation() {
    return before;
  }

  public double violationLevelAfterViolation() {
    return after;
  }

  public double addedViolationPoints() {
    return Math.round((after - before) * 1000d) / 1000d;
  }

  public Reaction reaction() {
    return reaction;
  }

  public void suggestReaction(Reaction reaction) {
    this.reaction = Objects.requireNonNull(reaction, "reaction");
  }

  /** Either alternative to normal reporting counts as cancellation. */
  @Override
  public boolean isCancelled() {
    return reaction != Reaction.INTERRUPT_AND_REPORT;
  }

  @Override
  public void setCancelled(boolean cancelled) {
    reaction = cancelled ? Reaction.IGNORE : Reaction.INTERRUPT_AND_REPORT;
  }
}
