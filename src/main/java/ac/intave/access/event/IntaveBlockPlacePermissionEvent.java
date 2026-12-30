package ac.intave.access.event;

import java.util.UUID;

public final class IntaveBlockPlacePermissionEvent extends CancellableEvent {
  private final BlockSnapshot block;
  private final boolean mainHand;
  private final int direction;
  private final int variant;

  public IntaveBlockPlacePermissionEvent(UUID playerId, BlockSnapshot block, boolean mainHand,
                                         int direction, int variant) {
    super(playerId);
    this.block = block;
    this.mainHand = mainHand;
    this.direction = direction;
    this.variant = variant;
  }

  public BlockSnapshot block() {
    return block;
  }

  public boolean isMainHand() {
    return mainHand;
  }

  public int enumDirection() {
    return direction;
  }

  public int variant() {
    return variant;
  }
}
