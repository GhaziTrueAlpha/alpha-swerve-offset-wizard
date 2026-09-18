package frc.robot.calibration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SwerveCalibrationWizard {
    public enum Phase { IDLE, ALIGN, SAMPLING, READY, APPLIED }

    private final String[] moduleNames;
    private final int targetSamples;
    private final double maxSpreadRotations;
    private final List<List<Double>> samples;
    private Phase phase = Phase.IDLE;
    private CalibrationResult lastResult;

    public SwerveCalibrationWizard(String[] moduleNames, int targetSamples, double maxSpreadRotations) {
        if (moduleNames == null || moduleNames.length == 0 || moduleNames.length > 12) {
            throw new IllegalArgumentException("provide 1 to 12 module names");
        }
        if (targetSamples < 1 || targetSamples > 50) throw new IllegalArgumentException("targetSamples must be between 1 and 50");
        if (!(maxSpreadRotations > 0.0) || !(maxSpreadRotations < 0.5) || !Double.isFinite(maxSpreadRotations)) {
            throw new IllegalArgumentException("maxSpreadRotations must be finite and between 0 and 0.5");
        }
        this.moduleNames = new String[moduleNames.length];
        for (int i = 0; i < moduleNames.length; i++) {
            String name = moduleNames[i] == null ? "" : moduleNames[i].trim();
            if (name.isEmpty()) throw new IllegalArgumentException("module name at index " + i + " is empty");
            for (int j = 0; j < i; j++) {
                if (this.moduleNames[j].equalsIgnoreCase(name)) throw new IllegalArgumentException("duplicate module name: " + name);
            }
            this.moduleNames[i] = name;
        }
        this.targetSamples = targetSamples;
        this.maxSpreadRotations = maxSpreadRotations;
        this.samples = new ArrayList<>();
        for (int i = 0; i < moduleNames.length; i++) this.samples.add(new ArrayList<Double>());
    }

    public Phase phase() {
        return phase;
    }

    public String[] moduleNames() {
        return moduleNames.clone();
    }

    public int moduleCount() {
        return moduleNames.length;
    }

    public String moduleName(int index) {
        checkIndex(index);
        return moduleNames[index];
    }

    public int targetSamples() {
        return targetSamples;
    }

    public double maxSpreadRotations() {
        return maxSpreadRotations;
    }

    public int sampleCount(int index) {
        checkIndex(index);
        return samples.get(index).size();
    }

    public int remainingFor(int index) {
        checkIndex(index);
        return Math.max(0, targetSamples - samples.get(index).size());
    }

    public int totalSamples() {
        int total = 0;
        for (List<Double> moduleSamples : samples) total += moduleSamples.size();
        return total;
    }

    public boolean hasSamples() {
        return totalSamples() > 0;
    }

    public void begin() {
        for (List<Double> moduleSamples : samples) moduleSamples.clear();
        lastResult = null;
        phase = Phase.ALIGN;
    }

    public void capture(double[] rawRotations) {
        if (phase == Phase.IDLE) throw new IllegalStateException("call begin() before capturing samples");
        if (phase == Phase.READY || phase == Phase.APPLIED) {
            throw new IllegalStateException("capture closed; call begin() or retry a module");
        }
        if (rawRotations == null || rawRotations.length != moduleNames.length) {
            throw new IllegalArgumentException("expected " + moduleNames.length + " raw rotations");
        }
        double[] normalized = new double[rawRotations.length];
        for (int i = 0; i < rawRotations.length; i++) {
            if (!Double.isFinite(rawRotations[i])) {
                throw new IllegalArgumentException("raw rotation for " + moduleNames[i] + " is not finite");
            }
            normalized[i] = AngleMath.normalizeUnit(rawRotations[i]);
        }
        for (int i = 0; i < moduleNames.length; i++) {
            if (samples.get(i).size() < targetSamples) samples.get(i).add(normalized[i]);
        }
        lastResult = null;
        phase = allFull() ? Phase.READY : Phase.SAMPLING;
    }

    public void retryModule(int index) {
        checkIndex(index);
        if (phase == Phase.IDLE || phase == Phase.APPLIED) {
            throw new IllegalStateException("call begin() before retrying a module");
        }
        samples.get(index).clear();
        lastResult = null;
        phase = totalSamples() == 0 ? Phase.ALIGN : Phase.SAMPLING;
    }

    public CalibrationResult evaluate() {
        if (totalSamples() == 0) throw new IllegalStateException("no samples captured yet");
        int count = moduleNames.length;
        double[] offsets = new double[count];
        double[] spreads = new double[count];
        boolean[] valid = new boolean[count];
        int[] counts = new int[count];
        for (int i = 0; i < count; i++) {
            counts[i] = samples.get(i).size();
            if (counts[i] == 0) {
                offsets[i] = 0.0;
                spreads[i] = 0.5;
                valid[i] = false;
                continue;
            }
            double[] values = new double[counts[i]];
            for (int j = 0; j < counts[i]; j++) values[j] = samples.get(i).get(j);
            double mean = AngleMath.circularMean(values);
            double spread = AngleMath.maxDeviation(values, mean);
            offsets[i] = mean;
            spreads[i] = spread;
            valid[i] = spread <= maxSpreadRotations + 1e-12;
        }
        return new CalibrationResult(moduleNames, offsets, spreads, valid, counts);
    }

    public CalibrationResult complete() {
        if (phase != Phase.READY) {
            throw new IllegalStateException("capture " + targetSamples + " samples for every module before completing");
        }
        CalibrationResult result = evaluate();
        lastResult = result;
        if (!result.allValid()) {
            throw new IllegalStateException("spread above " + maxSpreadRotations + " rotations for: " + result.invalidModules()
                + "; retry those modules before completing");
        }
        phase = Phase.APPLIED;
        return result;
    }

    public void saveOffsets(OffsetStore store) {
        if (store == null) throw new IllegalArgumentException("offset store required");
        if (phase != Phase.APPLIED || lastResult == null) throw new IllegalStateException("complete calibration before saving offsets");
        Map<String, Double> merged = new LinkedHashMap<>();
        Map<String, Double> existing = store.load(Arrays.asList(moduleNames));
        if (existing != null) merged.putAll(existing);
        for (int i = 0; i < moduleNames.length; i++) merged.put(moduleNames[i], lastResult.offset(i));
        store.save(merged);
    }

    public String stepText() {
        switch (phase) {
            case IDLE:
                return "Press Start to begin calibrating " + moduleNames.length + " modules.";
            case ALIGN:
                return "Step 1: point every wheel straight ahead, then press Capture " + targetSamples + " times without moving the robot.";
            case SAMPLING: {
                StringBuilder need = new StringBuilder();
                for (int i = 0; i < moduleNames.length; i++) {
                    int left = remainingFor(i);
                    if (left > 0) {
                        if (need.length() > 0) need.append(", ");
                        need.append(moduleNames[i]).append(" x").append(left);
                    }
                }
                return "Step 2: hold still and press Capture. Still needed: " + need;
            }
            case READY:
                return "Step 3: review spreads, Retry any noisy module, then press Complete to lock offsets.";
            case APPLIED:
                return "Step 4: offsets locked. Copy Constants or press Save to write them to Preferences.";
            default:
                return "";
        }
    }

    private boolean allFull() {
        for (List<Double> moduleSamples : samples) if (moduleSamples.size() < targetSamples) return false;
        return true;
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= moduleNames.length) throw new IllegalArgumentException("module index out of range: " + index);
    }
}
