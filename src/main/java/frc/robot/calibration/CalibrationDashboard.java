package frc.robot.calibration;

import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;

import java.util.function.DoubleSupplier;

public final class CalibrationDashboard {
    private static final String PREFIX = "SwerveCal/";
    private final SwerveCalibrationWizard wizard;
    private final DoubleSupplier[] rawRotations;
    private final OffsetStore store;
    private String status = "Idle";

    public CalibrationDashboard(SwerveCalibrationWizard wizard, DoubleSupplier[] rawRotations, OffsetStore store) {
        if (wizard == null) throw new IllegalArgumentException("wizard required");
        if (rawRotations == null || rawRotations.length != wizard.moduleCount()) {
            throw new IllegalArgumentException("expected " + wizard.moduleCount() + " raw rotation suppliers");
        }
        for (int i = 0; i < rawRotations.length; i++) {
            if (rawRotations[i] == null) throw new IllegalArgumentException("raw rotation supplier " + i + " is null");
        }
        if (store == null) throw new IllegalArgumentException("offset store required");
        this.wizard = wizard;
        this.rawRotations = rawRotations.clone();
        this.store = store;
    }

    public void initialize() {
        wizard.begin();
        status = "Calibration started";
        publish();
    }

    public String status() {
        return status;
    }

    public void periodic() {
        try {
            if (poll("Start")) {
                wizard.begin();
                status = "Calibration started";
            }
            if (poll("Capture")) {
                wizard.capture(readRaw());
                status = "Captured sample set (" + totalCaptured() + " total samples)";
            }
            if (poll("Complete")) {
                CalibrationResult result = wizard.complete();
                status = "Locked " + result.moduleCount() + " offsets";
            }
            if (poll("Save")) {
                wizard.saveOffsets(store);
                status = "Saved offsets through offset store";
            }
        } catch (RuntimeException e) {
            status = "Error: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
        publish();
    }

    private double[] readRaw() {
        double[] raw = new double[rawRotations.length];
        for (int i = 0; i < rawRotations.length; i++) raw[i] = rawRotations[i].getAsDouble();
        return raw;
    }

    private int totalCaptured() {
        int total = 0;
        for (int i = 0; i < wizard.moduleCount(); i++) total += wizard.sampleCount(i);
        return total;
    }

    private static boolean poll(String name) {
        String key = PREFIX + name;
        boolean pressed = SmartDashboard.getBoolean(key, false);
        if (pressed) SmartDashboard.putBoolean(key, false);
        return pressed;
    }

    private void publish() {
        SmartDashboard.putString(PREFIX + "Step", wizard.stepText());
        SmartDashboard.putString(PREFIX + "Phase", wizard.phase().name());
        SmartDashboard.putString(PREFIX + "Status", status);
        if (!wizard.hasSamples()) return;
        CalibrationResult preview = wizard.evaluate();
        SmartDashboard.putString(PREFIX + "Constants", preview.constantsBlock());
        SmartDashboard.putString(PREFIX + "Summary", preview.summaryText());
        for (int i = 0; i < wizard.moduleCount(); i++) {
            String name = wizard.moduleName(i);
            SmartDashboard.putNumber(PREFIX + name + "/Samples", preview.sampleCount(i));
            SmartDashboard.putNumber(PREFIX + name + "/OffsetRotations", preview.offset(i));
            SmartDashboard.putNumber(PREFIX + name + "/SpreadRotations", preview.spread(i));
            SmartDashboard.putBoolean(PREFIX + name + "/Valid", preview.valid(i));
        }
    }
}
