package de.jpx3.intave.access;

public final class UnsupportedFallbackOperationException extends IntaveInternalException {
  public static final UnsupportedFallbackOperationException INSTANCE = new UnsupportedFallbackOperationException("Player gone already?");

  private UnsupportedFallbackOperationException(String message) {
    super(message);
  }

  @Override
  public synchronized Throwable fillInStackTrace() {
    setStackTrace(new StackTraceElement[0]);
    return this;
  }
}
