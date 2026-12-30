package ac.intave.access.event;

/** Priorities run from LOWEST to MONITOR. Use MONITOR only to observe the outcome. */
public enum EventPriority {
  LOWEST,
  LOW,
  NORMAL,
  HIGH,
  HIGHEST,
  MONITOR
}
