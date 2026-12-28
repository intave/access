package de.jpx3.intave.access.cloud;

import de.jpx3.intave.access.IntaveAccessException;

public final class CloudUnavailableException extends IntaveAccessException {
  public CloudUnavailableException(String message) {
    super(message);
  }

  public CloudUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }
}
