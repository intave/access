package de.jpx3.intave;

import de.jpx3.intave.access.IntaveAccess;
import de.jpx3.intave.access.IntaveColdException;

import java.lang.ref.WeakReference;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

public final class IntaveAccessor {
  private static final AtomicReference<IntaveAccess> ACCESS = new AtomicReference<>();

  private IntaveAccessor() {
  }

  public static void register(IntaveAccess access) {
    Objects.requireNonNull(access, "access");
    if (!ACCESS.compareAndSet(null, access)) {
      throw new IllegalStateException("Intave access is already registered");
    }
  }

  public static void unregister(IntaveAccess access) {
    ACCESS.compareAndSet(access, null);
  }

  public static boolean loaded() {
    return ACCESS.get() != null;
  }

  public static Optional<IntaveAccess> access() {
    return Optional.ofNullable(ACCESS.get());
  }

  public static WeakReference<IntaveAccess> weakAccess() {
    return new WeakReference<>(unsafeAccess());
  }

  public static IntaveAccess unsafeAccess() {
    IntaveAccess access = ACCESS.get();
    if (access == null) {
      throw new IntaveColdException("Intave offline");
    }
    return access;
  }
}
