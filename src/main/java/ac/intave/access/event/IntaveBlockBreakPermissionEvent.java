package ac.intave.access.event;

import java.util.UUID;

public final class IntaveBlockBreakPermissionEvent extends CancellableEvent {
  private final BlockSnapshot block;

  public IntaveBlockBreakPermissionEvent(UUID playerId, BlockSnapshot block) {
    super(playerId);
    this.block = block;
  }

  public BlockSnapshot block() {
    return block;
  }
}
