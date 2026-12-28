package de.jpx3.intave.access.player.trust;

import java.util.Arrays;
import java.util.Deque;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class SelectiveTrustfactorResolver implements TrustFactorResolver {
  private static final long TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(10);
  private final TrustFactorResolver[] resolvers;
  private final Deque<Selection> pending = new ConcurrentLinkedDeque<>();

  public SelectiveTrustfactorResolver(TrustFactorResolver... resolvers) {
    if (resolvers.length == 0) {
      throw new IllegalArgumentException("At least one trust factor resolver is required");
    }
    this.resolvers = resolvers.clone();
    for (TrustFactorResolver resolver : this.resolvers) {
      Objects.requireNonNull(resolver, "resolver");
    }
  }

  @Override
  public void resolve(UUID playerId, Consumer<TrustFactor> callback) {
    long now = System.nanoTime();
    for (Selection selection : pending) {
      selection.finishIfIdle(now);
    }
    Selection selection = new Selection(playerId, callback);
    pending.addFirst(selection);
    try {
      for (int i = 0; i < resolvers.length; i++) {
        int index = i;
        resolvers[i].resolve(playerId, factor -> selection.accept(index, factor));
      }
    } catch (RuntimeException failure) {
      pending.remove(selection);
      throw failure;
    }
  }

  public void issueTrustFactor(UUID playerId, TrustFactor factor) {
    for (Selection selection : pending) {
      if (selection.playerId.equals(playerId)) {
        selection.accept(-1, factor);
        return;
      }
    }
  }

  private final class Selection {
    private final UUID playerId;
    private final Consumer<TrustFactor> callback;
    private final boolean[] answered = new boolean[resolvers.length];
    private int remaining = resolvers.length;
    private TrustFactor highest;
    private long lastReply = System.nanoTime();

    private Selection(UUID playerId, Consumer<TrustFactor> callback) {
      this.playerId = Objects.requireNonNull(playerId, "playerId");
      this.callback = Objects.requireNonNull(callback, "callback");
    }

    private void accept(int index, TrustFactor factor) {
      Objects.requireNonNull(factor, "factor");
      synchronized (this) {
        if (remaining == 0 || (index >= 0 && answered[index])) {
          return;
        }
        if (index >= 0) {
          answered[index] = true;
        }
        if (highest == null || factor.atLeast(highest)) {
          highest = factor;
        }
        lastReply = System.nanoTime();
        remaining--;
        if (remaining > 0) {
          return;
        }
      }
      finish();
    }

    private void finishIfIdle(long now) {
      synchronized (this) {
        if (remaining == 0 || now - lastReply < TIMEOUT_NANOS) {
          return;
        }
        remaining = 0;
      }
      finish();
    }

    private void finish() {
      if (pending.remove(this) && highest != null) {
        callback.accept(highest);
      }
    }
  }

  @Override
  public String toString() {
    return "max{" + Arrays.toString(resolvers) + "}";
  }
}
