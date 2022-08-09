package frc.robot.calibration;

import java.util.ArrayList;
import java.util.List;

public final class SwerveCalibrationWizard {
    public enum Phase { IDLE, ALIGN, SAMPLING, READY, APPLIED }

    private final String[] moduleNames;
    private final int targetSamples;
    private final double maxSpreadRotations;
    private final List<List<Double>> samples;
    private Phase phase = Phase.IDLE;
    private CalibrationResult lastResult;

    public SwerveCalibrationWizard(String[] moduleNames, int targetSamples, double maxSpreadRotations) {
        if (moduleNames == null || moduleNames.length == 0) throw new IllegalArgumentException("provide at least one module name");
        if (targetSamples < 1) throw new IllegalArgumentException("targetSamples must be positive");
        if (!(maxSpreadRotations > 0.0) || !Double.isFinite(maxSpreadRotations)) throw new IllegalArgumentException("maxSpreadRotations must be finite and positive");
        this.moduleNames = moduleNames.clone();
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
        if (phase == Phase.READY || phase == Phase.APPLIED) throw new IllegalStateException("capture closed; call begin() or retry a module");
        if (rawRotations == null || rawRotations.length != moduleNames.length) {
            throw new IllegalArgumentException("expected " + moduleNames.length + " raw rotations");
        }
        double[] normalized = new double[rawRotations.length];
        for (int i = 0; i < rawRotations.length; i++) {
            if (!Double.isFinite(rawRotations[i])) throw new IllegalArgumentException("raw rotation for " + moduleNames[i] + " is not finite");
            normalized[i] = AngleMath.normalizeUnit(rawRotations[i]);
        }
        for (int i = 0; i < moduleNames.length; i++) {
            if (samples.get(i).size() < targetSamples) samples.get(i).add(normalized[i]);
        }
        lastResult = null;
        phase = allFull() ? Phase.READY : Phase.SAMPLING;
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
        if (phase != Phase.READY) throw new IllegalStateException("capture " + targetSamples + " samples for every module before completing");
        CalibrationResult result = evaluate();
        lastResult = result;
        if (!result.allValid()) {
            throw new IllegalStateException("spread above " + maxSpreadRotations + " rotations for: " + result.invalidModules());
        }
        phase = Phase.APPLIED;
        return result;
    }

    public String stepText() {
        switch (phase) {
            case IDLE:
                return "Press Start to begin calibrating " + moduleNames.length + " modules.";
            case ALIGN:
                return "Step 1: point every wheel straight ahead, then press Capture " + targetSamples + " times without moving the robot.";
            case SAMPLING:
                return "Step 2: hold still and keep pressing Capture.";
            case READY:
                return "Step 3: review spreads, retry any noisy module, then press Complete.";
            case APPLIED:
                return "Step 4: offsets locked. Copy Constants or press Save.";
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
