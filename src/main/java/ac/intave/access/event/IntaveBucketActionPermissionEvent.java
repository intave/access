package ac.intave.access.event;

import java.util.Optional;
import java.util.UUID;

public final class IntaveBucketActionPermissionEvent extends CancellableEvent {
  public enum BucketAction {
    FILL_BUCKET,
    EMPTY_BUCKET
  }

  private final BucketAction bucketAction;
  private final BlockSnapshot blockClicked;
  private final String blockFace;
  private final String bucket;
  private final ItemSnapshot itemInHand;

  public IntaveBucketActionPermissionEvent(UUID playerId, BucketAction bucketAction, BlockSnapshot blockClicked,
                                           String blockFace, String bucket, ItemSnapshot itemInHand) {
    super(playerId);
    this.bucketAction = bucketAction;
    this.blockClicked = blockClicked;
    this.blockFace = blockFace;
    this.bucket = bucket;
    this.itemInHand = itemInHand;
  }

  public BucketAction bucketAction() {
    return bucketAction;
  }

  public BlockSnapshot blockClicked() {
    return blockClicked;
  }

  public String blockFace() {
    return blockFace;
  }

  public String bucket() {
    return bucket;
  }

  public Optional<ItemSnapshot> itemInHand() {
    return Optional.ofNullable(itemInHand);
  }
}
