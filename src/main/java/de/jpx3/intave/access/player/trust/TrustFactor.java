/*
 * Copyright 2026 Intave
 *
 * This software is licensed under the PolyForm Perimeter License 1.0.0.
 * You may use this software for any purpose, except for providing to
 * others any product that competes with the software.
 *
 * A copy of the license is available at:
 *   https://polyformproject.org/licenses/perimeter/1.0.0/
 */

package de.jpx3.intave.access.player.trust;

import java.util.Locale;

public enum TrustFactor {
  BYPASS(1000, "\u00a7f"),
  GREEN(2, "\u00a7a"),
  YELLOW(1, "\u00a7e"),
  ORANGE(0, "\u00a76"),
  RED(-1, "\u00a7c"),
  DARK_RED(-2, "\u00a74");

  private final int factor;
  private final String chatColor;

  TrustFactor(int factor, String chatColor) {
    this.factor = factor;
    this.chatColor = chatColor;
  }

  public TrustFactor safer() {
    if (this == BYPASS || this == GREEN) {
      return this;
    }
    return values()[ordinal() - 1];
  }

  public TrustFactor unsafer() {
    if (this == BYPASS || this == DARK_RED) {
      return this;
    }
    return values()[ordinal() + 1];
  }

  public boolean atLeast(TrustFactor trustFactor) {
    return factor() >= trustFactor.factor();
  }

  public boolean atOrBelow(TrustFactor trustFactor) {
    return factor() <= trustFactor.factor();
  }

  public int factor() {
    return factor;
  }

  public String baseName() {
    return name().toLowerCase(Locale.ROOT).replace("_", "");
  }

  public String coloredBaseName() {
    return chatColor() + baseName();
  }

  public String chatColor() {
    return chatColor;
  }
}
