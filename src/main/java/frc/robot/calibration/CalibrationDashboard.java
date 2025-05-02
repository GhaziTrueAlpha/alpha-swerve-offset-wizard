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

    public void periodic() {
        try {
            if (poll("Start")) {
                wizard.begin();
                status = "Calibration started";
            }
            if (poll("Capture")) {
                wizard.capture(readRaw());
                status = "Captured sample set";
            }
            if (poll("Complete")) {
                wizard.complete();
                status = "Offsets locked";
            }
            if (poll("Save")) {
                wizard.saveOffsets(store);
                status = "Offsets saved";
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

    private static boolean poll(String name) {
        String key = PREFIX + name;
        boolean pressed = SmartDashboard.getBoolean(key, false);
        if (pressed) SmartDashboard.putBoolean(key, false);
        return pressed;
    }

    private void publish() {
        SmartDashboard.putString(PREFIX + "Step", wizard.stepText());
        SmartDashboard.putString(PREFIX + "Status", status);
        if (!wizard.hasSamples()) return;
        CalibrationResult preview = wizard.evaluate();
        SmartDashboard.putString(PREFIX + "Constants", preview.constantsBlock());
        SmartDashboard.putString(PREFIX + "Summary", preview.summaryText());
    }
}
