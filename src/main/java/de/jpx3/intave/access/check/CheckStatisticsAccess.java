package de.jpx3.intave.access.check;

import java.util.OptionalDouble;

public interface CheckStatisticsAccess {
  long totalProcesses();

  long totalPasses();

  long totalViolations();

  long totalFails();

  default OptionalDouble violationsPerProcess() {
    long processes = totalProcesses();
    return processes == 0 ? OptionalDouble.empty() : OptionalDouble.of((double) totalViolations() / processes);
  }
}
