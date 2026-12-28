package de.jpx3.intave.access.cloud;

import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class CloudAccess {
  private final BooleanSupplier connected;
  private final Predicate<CloudCapability> supported;
  private final Function<UUID, CompletableFuture<List<ViolationHistorySession>>> requestHistory;
  private final Function<UUID, CompletableFuture<Map<LocalDate, Playtime>>> requestPlaytime;

  public CloudAccess(
    BooleanSupplier connected,
    Function<UUID, CompletableFuture<List<ViolationHistorySession>>> requestHistory
  ) {
    this(connected, capability -> capability == CloudCapability.VIOLATION_HISTORY, requestHistory, id -> {
      throw new UnsupportedOperationException("This host does not provide playtime history");
    });
  }

  public CloudAccess(
    BooleanSupplier connected,
    Predicate<CloudCapability> supported,
    Function<UUID, CompletableFuture<List<ViolationHistorySession>>> requestHistory,
    Function<UUID, CompletableFuture<Map<LocalDate, Playtime>>> requestPlaytime
  ) {
    this.connected = Objects.requireNonNull(connected, "connected");
    this.supported = Objects.requireNonNull(supported, "supported");
    this.requestHistory = Objects.requireNonNull(requestHistory, "requestHistory");
    this.requestPlaytime = Objects.requireNonNull(requestPlaytime, "requestPlaytime");
  }

  public boolean isCloudActive() {
    return connected.getAsBoolean();
  }

  public boolean supports(CloudCapability capability) {
    Objects.requireNonNull(capability, "capability");
    return isCloudActive() && supported.test(capability);
  }

  public Set<CloudCapability> capabilities() {
    if (!isCloudActive()) {
      return Collections.emptySet();
    }
    EnumSet<CloudCapability> available = EnumSet.allOf(CloudCapability.class);
    available.removeIf(capability -> !supported.test(capability));
    return Collections.unmodifiableSet(available);
  }

  public CompletableFuture<ViolationHistory> violationHistory(UUID playerId) {
    Objects.requireNonNull(playerId, "playerId");
    return request(CloudCapability.VIOLATION_HISTORY, () -> requestHistory.apply(playerId)
      .thenApply(sessions -> new ViolationHistory(playerId, sessions)));
  }

  public CompletableFuture<PlaytimeHistory> playtimeHistory(UUID playerId) {
    Objects.requireNonNull(playerId, "playerId");
    return request(CloudCapability.PLAYTIME_HISTORY, () -> requestPlaytime.apply(playerId)
      .thenApply(days -> new PlaytimeHistory(playerId, days)));
  }

  private <T> CompletableFuture<T> request(CloudCapability capability, Supplier<CompletableFuture<T>> send) {
    try {
      if (!isCloudActive()) {
        throw new CloudUnavailableException("Intave Cloud is offline");
      }
      if (!supported.test(capability)) {
        throw new UnsupportedOperationException("Intave Cloud does not support " + capability);
      }
      return send.get();
    } catch (RuntimeException failure) {
      CompletableFuture<T> result = new CompletableFuture<>();
      result.completeExceptionally(failure);
      return result;
    }
  }
}
