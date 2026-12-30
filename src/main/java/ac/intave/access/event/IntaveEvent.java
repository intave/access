package ac.intave.access.event;

import ac.intave.access.IntaveAccessor;
import ac.intave.access.player.PlayerAccess;

import java.util.Objects;
import java.util.UUID;

public abstract class IntaveEvent {
  private final UUID playerId;

  protected IntaveEvent(UUID playerId) {
    this.playerId = Objects.requireNonNull(playerId, "playerId");
  }

  public final UUID playerId() {
    return playerId;
  }

  /** Resolves the live session. Use playerId() if the player may have disconnected. */
  public final PlayerAccess playerAccess() {
    return IntaveAccessor.unsafeAccess().player(playerId);
  }
}
