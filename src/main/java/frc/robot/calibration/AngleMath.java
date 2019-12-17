package frc.robot.calibration;

public final class AngleMath {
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

    private static void requireFinite(double value, String name) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException(name + " must be finite");
    }
}
