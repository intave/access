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

package ac.intave.access.check;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public enum Check {
  AUTOCLICKER("Autoclicker", Category.COMBAT, "clickpatterns", "clickspeedlimiter"),
  CLOUD("Cloud", Category.OTHER),
  FILTER("Filter", Category.NETWORK, "filters"),
  HITBOX("Hitbox", Category.COMBAT, "attackraytrace"),
  INTERACTION("Interaction", Category.INTERACTION, "interactionraytrace", "breakspeedlimiter"),
  INVENTORY("Inventory", Category.INTERACTION, "inventoryclickanalysis", "inventoryanalysis"),
  KILLAURA("Killaura", Category.COMBAT, "heuristics"),
  MOVEMENT("Movement", Category.MOVEMENT, "physics"),
  PROTOCOL("Protocol", Category.NETWORK, "protocolscanner"),
  SCAFFOLD("Scaffold", Category.INTERACTION, "placementanalysis"),
  TIMER("Timer", Category.NETWORK),
  MACRO("Macro", Category.COMBAT);

  public enum Category {
    COMBAT, INTERACTION, MOVEMENT, NETWORK, OTHER
  }

  public static final String DEFAULT_THRESHOLD = "thresholds";

  // Keep existing API field references valid across the rename.
  @Deprecated public static final Check ATTACK_RAYTRACE = HITBOX;
  @Deprecated public static final Check BREAK_SPEED_LIMITER = INTERACTION;
  @Deprecated public static final Check CLICK_PATTERNS = AUTOCLICKER;
  @Deprecated public static final Check CLICK_SPEED_LIMITER = AUTOCLICKER;
  @Deprecated public static final Check FILTERS = FILTER;
  @Deprecated public static final Check HEURISTICS = KILLAURA;
  @Deprecated public static final Check INTERACTION_RAYTRACE = INTERACTION;
  @Deprecated public static final Check INVENTORY_CLICK_ANALYSIS = INVENTORY;
  @Deprecated public static final Check PHYSICS = MOVEMENT;
  @Deprecated public static final Check PLACEMENT_ANALYSIS = SCAFFOLD;
  @Deprecated public static final Check PROTOCOL_SCANNER = PROTOCOL;

  private static final Map<String, Check> LOOKUP_MAP = new HashMap<>();

  static {
    for (Check value : values()) {
      LOOKUP_MAP.put(value.key, value);
      for (String legacyName : value.legacyNames) {
        LOOKUP_MAP.put(legacyName, value);
      }
    }
  }

  private final String typeName;
  private final String key;
  private final Category category;
  private final List<String> legacyNames;

  Check(String name, Category category, String... legacyNames) {
    this.typeName = name;
    this.key = name.toLowerCase(Locale.ROOT);
    this.category = category;
    this.legacyNames = Collections.unmodifiableList(Arrays.asList(legacyNames));
  }

  public static Check fromName(String name) {
    return LOOKUP_MAP.get(name.toLowerCase(Locale.ROOT));
  }

  public static String canonicalKey(String name) {
    return canonicalKey(name, DEFAULT_THRESHOLD);
  }

  public static String canonicalKey(String name, String threshold) {
    Check check = owner(fromName(name), threshold);
    return check == null ? name.toLowerCase(Locale.ROOT) : check.key;
  }

  static Check owner(Check check, String threshold) {
    if (check == AUTOCLICKER && "spear-swap.thresholds".equalsIgnoreCase(threshold)) {
      return MACRO;
    }
    if (check == TIMER && "statistics".equalsIgnoreCase(threshold)) {
      return MACRO;
    }
    return check;
  }

  public static String canonicalThreshold(String name, String threshold) {
    if (threshold == null) {
      threshold = DEFAULT_THRESHOLD;
    }
    if ("spear-swap.thresholds".equalsIgnoreCase(threshold) && owner(fromName(name), threshold) == MACRO) {
      return DEFAULT_THRESHOLD;
    }
    if ("statistics".equalsIgnoreCase(threshold) && owner(fromName(name), threshold) == MACRO) {
      return "statistics";
    }
    if ("clickspeedlimiter".equalsIgnoreCase(name) && !threshold.startsWith("speed-limit.")) {
      return "speed-limit." + threshold;
    }
    if ("break-speed.thresholds".equalsIgnoreCase(threshold) && fromName(name) == INTERACTION) {
      return DEFAULT_THRESHOLD;
    }
    return threshold;
  }

  public String typeName() {
    return typeName;
  }

  public String key() {
    return key;
  }

  public Category category() {
    return category;
  }

  public List<String> legacyNames() {
    return legacyNames;
  }
}
