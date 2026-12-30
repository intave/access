package ac.intave.access.event;

import java.util.UUID;

/** Cancelling a proposed correction prevents its effect and leaves any associated violation unchanged. */
public final class IntaveCorrectionEvent extends CancellableEvent {
  private final String checkName;
  private final CorrectionType type;
  private final String reason;
  private final String details;

  public IntaveCorrectionEvent(UUID playerId, String checkName, CorrectionType type, String reason, String details) {
    super(playerId);
    this.checkName = checkName;
    this.type = type;
    this.reason = reason;
    this.details = details;
  }

  /** Returns "mitigation" when there is no originating check. */
  public String checkName() {
    return checkName;
  }

  public CorrectionType type() {
    return type;
  }

  public String reason() {
    return reason;
  }

  public String details() {
    return details;
  }
}
