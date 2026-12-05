import frc.robot.calibration.AngleMath;
import frc.robot.calibration.CalibrationResult;
import frc.robot.calibration.OffsetStore;
import frc.robot.calibration.SwerveCalibrationWizard;
import frc.robot.calibration.SwerveCalibrationWizard.Phase;

import java.util.LinkedHashMap;
import java.util.Map;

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

    private static final class MemoryStore implements OffsetStore {
        final Map<String, Double> data = new LinkedHashMap<>();
        int saves = 0;

        @Override
        public void save(Map<String, Double> offsets) {
            saves++;
            data.clear();
            data.putAll(offsets);
        }

        @Override
        public Map<String, Double> load(Iterable<String> moduleNames) {
            return new LinkedHashMap<>(data);
        }
    }

    private static void testAngleMath() {
        near(AngleMath.normalizeUnit(1.25), 0.25, 1e-12, "unit wrap above one");
        near(AngleMath.normalizeUnit(-0.25), 0.75, 1e-12, "unit wrap below zero");
        near(AngleMath.normalizeSigned(0.75), -0.25, 1e-12, "signed wrap");
        near(AngleMath.normalizeSigned(0.5), -0.5, 1e-12, "signed half boundary");
        near(AngleMath.normalizeSigned(-0.75), 0.25, 1e-12, "signed negative wrap");
        near(AngleMath.shortestDelta(0.98, 0.02), 0.04, 1e-12, "forward seam delta");
        near(AngleMath.shortestDelta(0.02, 0.98), -0.04, 1e-12, "backward seam delta");
        near(AngleMath.circularMean(new double[]{0.98, 0.02}), 0.0, 1e-9, "mean across seam");
        near(AngleMath.circularMean(new double[]{0.10, 0.11, 0.12}), 0.11, 1e-6, "mean clustered");
        near(AngleMath.spread(new double[]{0.10, 0.11, 0.12}), 0.01, 1e-6, "spread clustered");
        check(AngleMath.spread(new double[]{0.0, 0.5}) > 0.2, "cancelling samples look noisy");
        check(throwsIAE(() -> AngleMath.circularMean(new double[0])), "empty samples rejected");
        check(throwsIAE(() -> AngleMath.circularMean(null)), "null samples rejected");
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
        check(throwsISE(() -> wizard.retryModule(0)), "retry after completion rejected");
    }

    private static void testRetryAndNoisyModule() {
        SwerveCalibrationWizard wizard = new SwerveCalibrationWizard(new String[]{"FL", "FR"}, 2, 0.005);
        wizard.begin();
        wizard.capture(new double[]{0.10, 0.20});
        wizard.capture(new double[]{0.15, 0.202});
        check(wizard.phase() == Phase.READY, "two captures reach ready");
        CalibrationResult bad = wizard.evaluate();
        check(!bad.allValid() && !bad.valid(0) && bad.valid(1), "only noisy module invalid");
        check(bad.invalidModules().equals("FL"), "invalid module listed");
        check(throwsISE(wizard::complete), "noisy spread blocks completion");
        check(wizard.phase() == Phase.READY, "failed completion stays in ready");
        wizard.retryModule(0);
        check(wizard.phase() == Phase.SAMPLING, "retry reopens sampling");
        check(wizard.sampleCount(0) == 0 && wizard.sampleCount(1) == 2, "retry clears one module only");
        wizard.capture(new double[]{0.101, 0.999});
        check(wizard.phase() == Phase.SAMPLING && wizard.sampleCount(0) == 1 && wizard.sampleCount(1) == 2, "full module ignores extra captures");
        wizard.capture(new double[]{0.102, 0.999});
        check(wizard.phase() == Phase.READY && wizard.sampleCount(0) == 2, "retried module refilled");
        CalibrationResult fixed = wizard.complete();
        near(fixed.offset(0), 0.1015, 1e-4, "retried FL offset");
        near(fixed.offset(1), 0.201, 1e-4, "FR offset preserved");
    }

    private static void testValidationAndPersistence() {
        check(throwsIAE(() -> new SwerveCalibrationWizard(new String[0], 3, 0.01)), "no modules rejected");
        check(throwsIAE(() -> new SwerveCalibrationWizard(new String[]{"FL", " fl "}, 3, 0.01)), "duplicate names rejected");
        check(throwsIAE(() -> new SwerveCalibrationWizard(new String[]{"FL"}, 0, 0.01)), "zero target rejected");
        check(throwsIAE(() -> new SwerveCalibrationWizard(new String[]{"FL"}, 51, 0.01)), "oversized target rejected");
        check(throwsIAE(() -> new SwerveCalibrationWizard(new String[]{"FL"}, 3, 0.0)), "zero spread rejected");
        check(throwsIAE(() -> new SwerveCalibrationWizard(new String[]{"FL"}, 3, 0.5)), "half-turn spread rejected");
        check(throwsIAE(() -> new SwerveCalibrationWizard(new String[]{"   "}, 3, 0.01)), "blank module name rejected");

        SwerveCalibrationWizard wizard = new SwerveCalibrationWizard(new String[]{"FL", "FR", "BL", "BR"}, 2, 0.01);
        check(throwsISE(() -> wizard.retryModule(0)), "retry before begin rejected");
        wizard.begin();
        check(throwsIAE(() -> wizard.capture(null)), "null raw rejected");
        check(throwsIAE(() -> wizard.capture(new double[]{0.1, 0.2})), "wrong raw length rejected");
        check(throwsIAE(() -> wizard.capture(new double[]{0.1, Double.NaN, 0.3, 0.4})), "non-finite raw rejected");
        check(wizard.phase() == Phase.ALIGN && wizard.sampleCount(0) == 0, "failed capture leaves state untouched");
        wizard.capture(new double[]{0.100, 0.200, 0.300, 0.400});
        wizard.capture(new double[]{0.102, 0.202, 0.302, 0.402});
        check(wizard.phase() == Phase.READY, "valid captures reach ready");
        CalibrationResult result = wizard.complete();
        check(result.allValid(), "valid result");
        MemoryStore store = new MemoryStore();
        store.data.put("FR", 0.99);
        wizard.saveOffsets(store);
        check(store.saves == 1 && store.data.size() == 4, "offsets saved once for all modules");
        near(store.data.get("FL"), 0.101, 1e-4, "FL saved");
        near(store.data.get("FR"), 0.201, 1e-4, "FR overwritten");
        check(throwsIAE(() -> wizard.saveOffsets(null)), "null store rejected");
        check(throwsIAE(() -> wizard.retryModule(9)), "bad module index rejected");
        check(wizard.moduleName(0).equals("FL") && wizard.moduleCount() == 4, "module metadata exposed");
    }

    private static void testFormattingAndStoreMerge() {
        SwerveCalibrationWizard wizard = new SwerveCalibrationWizard(new String[]{"Front Left", "Rear-Right"}, 1, 0.01);
        wizard.begin();
        check(throwsISE(wizard::evaluate), "evaluate before samples rejected");
        check(throwsISE(() -> wizard.saveOffsets(new MemoryStore())), "save before apply rejected");
        wizard.capture(new double[]{0.25, 0.75});
        CalibrationResult result = wizard.complete();
        near(result.offset(0), 0.25, 1e-9, "first offset");
        near(result.offset(1), -0.25, 1e-9, "wrapped second offset");
        String block = result.constantsBlock();
        check(block.contains("kFRONT_LEFT_OFFSET_ROTATIONS = 0.250000;"), "space sanitized in constant");
        check(block.contains("kREAR_RIGHT_OFFSET_ROTATIONS = -0.250000;"), "hyphen sanitized and negative formatted");
        check(block.contains("subtract it from the absolute reading"), "offset convention documented");
        String summary = result.summaryText();
        check(summary.contains("Front Left: offset +0.250000 rot") && summary.contains("Rear-Right: offset -0.250000 rot"), "summary formatting");
        MemoryStore store = new MemoryStore();
        store.data.put("Front Left", 0.4);
        store.data.put("Rear-Right", -0.4);
        wizard.saveOffsets(store);
        check(store.saves == 1 && store.data.size() == 2, "save merges and overwrites calibrated modules");
        near(store.data.get("Front Left"), 0.25, 1e-9, "front stored");
        near(store.data.get("Rear-Right"), -0.25, 1e-9, "rear stored");
        check(throwsISE(() -> wizard.retryModule(0)), "retry after apply rejected");
    }

    public static void main(String[] args) {
        testAngleMath();
        testHappyPath();
        testRetryAndNoisyModule();
        testValidationAndPersistence();
        testFormattingAndStoreMerge();
        System.out.println("CalibrationSelfTest passed " + checks + " checks");
    }
}
