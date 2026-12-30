package ac.intave.access.event;

import java.util.Objects;
import java.util.UUID;

public final class IntaveCommandExecutionEvent extends CancellableEvent {
  private String command;
  private final String violationCheck;
  private final String violationMessage;
  private final String violationDetails;
  private final double activationVL;
  private final boolean delayedExecute;

  public IntaveCommandExecutionEvent(UUID playerId, String command, String violationCheck, String violationMessage,
                                     String violationDetails, double activationVL, boolean delayedExecute) {
    super(playerId);
    this.command = Objects.requireNonNull(command, "command");
    this.violationCheck = violationCheck;
    this.violationMessage = violationMessage;
    this.violationDetails = violationDetails;
    this.activationVL = activationVL;
    this.delayedExecute = delayedExecute;
  }

  public String command() {
    return command;
  }

  public void setCommand(String command) {
    this.command = Objects.requireNonNull(command, "command");
  }

  public String violationCheck() {
    return violationCheck;
  }

  public String violationMessage() {
    return violationMessage;
  }

  public String violationDetails() {
    return violationDetails;
  }

  public double activationVL() {
    return activationVL;
  }

  public boolean delayedExecute() {
    return delayedExecute;
  }
}
