package ac.intave.access.event;

import java.util.Optional;
import java.util.UUID;

public final class IntaveInteractionPermissionEvent extends CancellableEvent {
  public enum Action {
    LEFT_CLICK_BLOCK,
    RIGHT_CLICK_BLOCK,
    LEFT_CLICK_AIR,
    RIGHT_CLICK_AIR,
    PHYSICAL
  }

  private final Action action;
  private final ItemSnapshot itemStack;
  private final BlockSnapshot block;
  private final String blockFace;

  public IntaveInteractionPermissionEvent(UUID playerId, Action action, ItemSnapshot itemStack,
                                          BlockSnapshot block, String blockFace) {
    super(playerId);
    this.action = action;
    this.itemStack = itemStack;
    this.block = block;
    this.blockFace = blockFace;
  }

  public Action action() {
    return action;
  }

  public Optional<ItemSnapshot> itemStack() {
    return Optional.ofNullable(itemStack);
  }

  public Optional<BlockSnapshot> block() {
    return Optional.ofNullable(block);
  }

  public Optional<String> blockFace() {
    return Optional.ofNullable(blockFace);
  }
}
