package ac.intave.access.event;

import java.util.UUID;

abstract class CancellableEvent extends IntaveEvent implements Cancellable {
  private boolean cancelled;

  CancellableEvent(UUID playerId) {
    super(playerId);
  }

  @Override
  public boolean isCancelled() {
    return cancelled;
  }

  @Override
  public void setCancelled(boolean cancelled) {
    this.cancelled = cancelled;
  }
}
