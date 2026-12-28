package de.jpx3.intave.access.check;

import java.util.Optional;

public final class CheckSnapshot {
  private final Check check;
  private final boolean enabled;
  private final MitigationStrategy mitigationStrategy;
  private final CheckSettings settings;
  private final Optional<CheckPerformance> performance;
  private final CheckStatisticsAccess statistics;

  CheckSnapshot(CheckAccess access) {
    check = access.enumCheck();
    enabled = access.enabled();
    mitigationStrategy = access.mitigationStrategy();
    settings = access.settings();
    performance = access.performance();
    CheckStatisticsAccess live = access.statistics();
    statistics = live == null ? null : new Counters(live);
  }

  public Check check() {
    return check;
  }

  public boolean enabled() {
    return enabled;
  }

  public MitigationStrategy mitigationStrategy() {
    return mitigationStrategy;
  }

  public CheckSettings settings() {
    return settings;
  }

  public Optional<CheckPerformance> performance() {
    return performance;
  }

  public Optional<CheckStatisticsAccess> statistics() {
    return Optional.ofNullable(statistics);
  }

  private static final class Counters implements CheckStatisticsAccess {
    private final long processes;
    private final long passes;
    private final long violations;
    private final long fails;

    private Counters(CheckStatisticsAccess live) {
      processes = live.totalProcesses();
      passes = live.totalPasses();
      violations = live.totalViolations();
      fails = live.totalFails();
    }

    @Override
    public long totalProcesses() {
      return processes;
    }

    @Override
    public long totalPasses() {
      return passes;
    }

    @Override
    public long totalViolations() {
      return violations;
    }

    @Override
    public long totalFails() {
      return fails;
    }
  }
}
