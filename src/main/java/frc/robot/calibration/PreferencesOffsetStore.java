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
        this.prefix = prefix;
    }

    @Override
    public void save(Map<String, Double> offsets) {
        for (Map.Entry<String, Double> entry : offsets.entrySet()) {
            Preferences.setDouble(prefix + entry.getKey(), entry.getValue());
        }
    }

    @Override
    public Map<String, Double> load(Iterable<String> moduleNames) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (String name : moduleNames) {
            String key = prefix + name;
            if (Preferences.containsKey(key)) out.put(name, Preferences.getDouble(key, 0.0));
        }
        return out;
    }
}
