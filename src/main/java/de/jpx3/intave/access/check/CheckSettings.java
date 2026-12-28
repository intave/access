package de.jpx3.intave.access.check;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class CheckSettings {
  private static final CheckSettings EMPTY = new CheckSettings(Collections.emptyMap());

  private final Map<String, Object> values;

  public CheckSettings(Map<String, ?> publicValues) {
    Map<String, Object> copy = new LinkedHashMap<>();
    publicValues.forEach((path, value) -> {
      String key = path.substring(path.lastIndexOf('.') + 1).trim();
      if (key.isEmpty() || key.equalsIgnoreCase("token")) {
        throw new IllegalArgumentException("Expected a public check setting path");
      }
      if (!isScalar(value)) {
        throw new IllegalArgumentException("Expected a boolean, string or number for " + path);
      }
      copy.put(path, value);
    });
    values = Collections.unmodifiableMap(copy);
  }

  private static boolean isScalar(Object value) {
    return value instanceof Boolean || value instanceof String
      || value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long
      || value instanceof Float || value instanceof Double;
  }

  public static CheckSettings empty() {
    return EMPTY;
  }

  public Map<String, Object> values() {
    return values;
  }

  public <T> Optional<T> get(String path, Class<T> type) {
    return Optional.ofNullable(values.get(path)).filter(type::isInstance).map(type::cast);
  }
}
