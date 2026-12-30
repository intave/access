package ac.intave.access.event;

public final class ItemSnapshot {
  private final String type;
  private final int amount;
  private final int durability;

  public ItemSnapshot(String type, int amount, int durability) {
    this.type = type;
    this.amount = amount;
    this.durability = durability;
  }

  public String type() {
    return type;
  }

  public int amount() {
    return amount;
  }

  public int durability() {
    return durability;
  }
}
