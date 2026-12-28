package de.jpx3.intave.access.player.trust;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

@FunctionalInterface
public interface TrustFactorResolver {
  void resolve(UUID playerId, Consumer<TrustFactor> callback);

  default CompletableFuture<TrustFactor> resolve(UUID playerId) {
    CompletableFuture<TrustFactor> result = new CompletableFuture<>();
    try {
      resolve(playerId, result::complete);
    } catch (RuntimeException failure) {
      result.completeExceptionally(failure);
    }
    return result;
  }

  static TrustFactorResolver fixed(TrustFactor factor) {
    Objects.requireNonNull(factor, "factor");
    return (playerId, callback) -> callback.accept(factor);
  }
}
