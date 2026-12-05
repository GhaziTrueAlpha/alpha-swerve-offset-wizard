package frc.robot.calibration;

import edu.wpi.first.wpilibj.Preferences;

import java.util.LinkedHashMap;
import java.util.Map;

public final class PreferencesOffsetStore implements OffsetStore {
    private final String prefix;

    public PreferencesOffsetStore() {
        this("SwerveCal/");
    }

    public PreferencesOffsetStore(String prefix) {
        if (prefix == null || prefix.trim().isEmpty()) throw new IllegalArgumentException("prefix required");
        this.prefix = prefix.trim();
    }

    public String prefix() {
        return prefix;
    }

    public boolean has(String moduleName) {
        return moduleName != null && !moduleName.trim().isEmpty() && Preferences.containsKey(prefix + moduleName.trim());
    }

    @Override
    public void save(Map<String, Double> offsets) {
        if (offsets == null) throw new IllegalArgumentException("offsets map required");
        for (Map.Entry<String, Double> entry : offsets.entrySet()) {
            String name = entry.getKey() == null ? "" : entry.getKey().trim();
            Double value = entry.getValue();
            if (name.isEmpty()) throw new IllegalArgumentException("module name required");
            if (value == null || !Double.isFinite(value)) throw new IllegalArgumentException("offset for " + name + " must be finite");
            Preferences.setDouble(prefix + name, AngleMath.normalizeSigned(value));
        }
    }

    @Override
    public Map<String, Double> load(Iterable<String> moduleNames) {
        Map<String, Double> out = new LinkedHashMap<>();
        if (moduleNames == null) return out;
        for (String rawName : moduleNames) {
            if (rawName == null || rawName.trim().isEmpty()) continue;
            String name = rawName.trim();
            String key = prefix + name;
            if (Preferences.containsKey(key)) out.put(name, AngleMath.normalizeSigned(Preferences.getDouble(key, 0.0)));
        }
        return out;
    }
}
