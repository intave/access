package ac.intave.access.event;

public interface Cancellable {
  boolean isCancelled();

  void setCancelled(boolean cancelled);
}
