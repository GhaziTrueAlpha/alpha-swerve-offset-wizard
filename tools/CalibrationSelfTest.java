import frc.robot.calibration.AngleMath;
import frc.robot.calibration.CalibrationResult;
import frc.robot.calibration.SwerveCalibrationWizard;
import frc.robot.calibration.SwerveCalibrationWizard.Phase;

public final class CalibrationSelfTest {
    private static int checks = 0;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static void near(double actual, double expected, double tolerance, String message) {
        check(Math.abs(actual - expected) <= tolerance, message + " (expected " + expected + ", got " + actual + ")");
    }

    private static boolean throwsIAE(Runnable action) {
        try { action.run(); return false; } catch (IllegalArgumentException e) { return true; }
    }

    private static boolean throwsISE(Runnable action) {
        try { action.run(); return false; } catch (IllegalStateException e) { return true; }
    }

    private static void testAngleMath() {
        near(AngleMath.normalizeUnit(1.25), 0.25, 1e-12, "unit wrap above one");
        near(AngleMath.normalizeUnit(-0.25), 0.75, 1e-12, "unit wrap below zero");
        near(AngleMath.normalizeSigned(0.75), -0.25, 1e-12, "signed wrap");
        near(AngleMath.normalizeSigned(0.5), -0.5, 1e-12, "signed half boundary");
        near(AngleMath.shortestDelta(0.98, 0.02), 0.04, 1e-12, "forward seam delta");
        near(AngleMath.shortestDelta(0.02, 0.98), -0.04, 1e-12, "backward seam delta");
        near(AngleMath.circularMean(new double[]{0.98, 0.02}), 0.0, 1e-9, "mean across seam");
        near(AngleMath.circularMean(new double[]{0.10, 0.11, 0.12}), 0.11, 1e-6, "mean clustered");
        near(AngleMath.spread(new double[]{0.10, 0.11, 0.12}), 0.01, 1e-6, "spread clustered");
        check(throwsIAE(() -> AngleMath.circularMean(new double[0])), "empty samples rejected");
        check(throwsIAE(() -> AngleMath.normalizeSigned(Double.POSITIVE_INFINITY)), "infinite rotations rejected");
    }

    private static void testHappyPath() {
        SwerveCalibrationWizard wizard = new SwerveCalibrationWizard(new String[]{"FL", "FR", "BL", "BR"}, 3, 0.01);
        check(wizard.phase() == Phase.IDLE, "initial phase");
        check(throwsISE(() -> wizard.capture(new double[]{0, 0, 0, 0})), "capture before begin rejected");
        wizard.begin();
        check(wizard.phase() == Phase.ALIGN, "align phase");
        check(wizard.stepText().contains("Step 1"), "align instructions");
        wizard.capture(new double[]{0.750, 0.250, 0.500, 0.995});
        wizard.capture(new double[]{0.752, 0.252, 0.503, -0.002});
        check(wizard.phase() == Phase.SAMPLING && wizard.sampleCount(0) == 2, "sampling phase");
        check(wizard.remainingFor(0) == 1 && wizard.stepText().contains("x1"), "remaining count in step text");
        wizard.capture(new double[]{0.748, 0.248, 0.497, 0.003});
        check(wizard.phase() == Phase.READY && wizard.sampleCount(0) == 3, "ready phase");

        CalibrationResult preview = wizard.evaluate();
        check(preview.allValid(), "preview valid");
        near(preview.offset(0), -0.25, 1e-4, "FL signed offset");
        near(AngleMath.normalizeUnit(preview.offset(0)), 0.75, 1e-4, "FL raw rotation");
        near(preview.spread(0), 0.002, 1e-4, "FL spread");
        near(AngleMath.normalizeUnit(preview.offset(2)), 0.5, 0.002, "BL offset wraps near half");
        near(preview.offset(3), -0.001333, 5e-4, "BR mean across seam");
        check(preview.sampleCount(0) == 3, "sample count exposed");

        CalibrationResult done = wizard.complete();
        check(wizard.phase() == Phase.APPLIED && done.allValid(), "completion applies calibration");
        String constants = done.constantsBlock();
        check(constants.contains("public static final double kFL_OFFSET_ROTATIONS = -0.250000;"), "FL constant generated");
        check(constants.contains("kBR_OFFSET_ROTATIONS"), "BR constant generated");
        check(done.summaryText().contains("FL: offset -0.250000 rot"), "summary formatted");
        check(throwsISE(() -> wizard.capture(new double[]{0.1, 0.2, 0.3, 0.4})), "capture locked after completion");
        check(throwsISE(wizard::complete), "complete twice rejected");
    }

    public static void main(String[] args) {
        testAngleMath();
        testHappyPath();
        System.out.println("CalibrationSelfTest passed " + checks + " checks");
    }
}
