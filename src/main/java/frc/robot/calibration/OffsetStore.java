package frc.robot.calibration;

import java.util.Map;

public interface OffsetStore {
    void save(Map<String, Double> offsets);

    Map<String, Double> load(Iterable<String> moduleNames);
}
