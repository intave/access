package ac.intave.access.event;

import java.util.UUID;

public final class IntaveCreateEmulatedEntityEvent extends IntaveEvent {
  private final int reservedEntityId;

  public IntaveCreateEmulatedEntityEvent(UUID observerId, int reservedEntityId) {
    super(observerId);
    this.reservedEntityId = reservedEntityId;
  }

  public UUID observerId() {
    return playerId();
  }

  public int reservedEntityId() {
    return reservedEntityId;
  }
}
