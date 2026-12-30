package ac.intave.access.event;

import java.util.UUID;

/** A block as seen by the player, with the material name used by the server. */
public final class BlockSnapshot {
  private final UUID worldId;
  private final int x;
  private final int y;
  private final int z;
  private final String type;

  public BlockSnapshot(UUID worldId, int x, int y, int z, String type) {
    this.worldId = worldId;
    this.x = x;
    this.y = y;
    this.z = z;
    this.type = type;
  }

  public UUID worldId() {
    return worldId;
  }

  public int x() {
    return x;
  }

  public int y() {
    return y;
  }

  public int z() {
    return z;
  }

  public String type() {
    return type;
  }
}
