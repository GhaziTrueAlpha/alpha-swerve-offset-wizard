package frc.robot.calibration;

public final class AngleMath {
    private static final double TWO_PI = 2.0 * Math.PI;

    private AngleMath() {
    }

    public static double normalizeUnit(double rotations) {
        requireFinite(rotations, "rotations");
        double wrapped = rotations % 1.0;
        if (wrapped < 0.0) wrapped += 1.0;
        if (wrapped >= 1.0) wrapped -= 1.0;
        return wrapped;
    }

    public static double normalizeSigned(double rotations) {
        return normalizeUnit(rotations + 0.5) - 0.5;
    }

    public static double shortestDelta(double fromRotations, double toRotations) {
        requireFinite(fromRotations, "fromRotations");
        requireFinite(toRotations, "toRotations");
        return normalizeSigned(toRotations - fromRotations);
    }

    public static double circularMean(double[] samples) {
        validateSamples(samples);
        double sumSin = 0.0;
        double sumCos = 0.0;
        for (double sample : samples) {
            double angle = TWO_PI * sample;
            sumSin += Math.sin(angle);
            sumCos += Math.cos(angle);
        }
        return normalizeSigned(Math.atan2(sumSin, sumCos) / TWO_PI);
    }

    public static double maxDeviation(double[] samples, double meanRotations) {
        validateSamples(samples);
        requireFinite(meanRotations, "meanRotations");
        double worst = 0.0;
        for (double sample : samples) {
            worst = Math.max(worst, Math.abs(shortestDelta(meanRotations, sample)));
        }
        return worst;
    }

    public static double spread(double[] samples) {
        return maxDeviation(samples, circularMean(samples));
    }

    private static void validateSamples(double[] samples) {
        if (samples == null || samples.length == 0) throw new IllegalArgumentException("at least one sample is required");
        for (double sample : samples) requireFinite(sample, "sample");
    }

    private static void requireFinite(double value, String name) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException(name + " must be finite");
    }
}
