# Swerve Offset Calibration Wizard

Swerve modules drive crooked or backwards after a wheel swap when absolute encoder offsets are recalculated by hand and wrap at the 0/1 rotation seam. This wizard walks the pit crew through straight-ahead capture on Shuffleboard/SmartDashboard, averages samples with circular statistics, rejects noisy modules, and prints paste-ready offset constants.

**Stack:** FRC - Java (WPILib)  
**Edition:** Public  
**Maintainer:** Alpha Insiders

## Features
- Wrap-safe circular mean and max-deviation checks for absolute rotations near the 0/1 seam
- Guided ALIGN, SAMPLING, READY and APPLIED phases with per-module retry when one wheel is bumped
- Shuffleboard-visible SmartDashboard prompts, live offset preview, constants block and Preferences save
- Testable OffsetStore contract, paste-ready Java constants and plain-Java self-test suite

## Quick start
```bash
Copy src/main/java/frc/robot/calibration into your robot project. Build a SwerveCalibrationWizard with your module names, construct CalibrationDashboard with one DoubleSupplier per absolute encoder (raw rotations), call initialize() once and periodic() every 20 ms, then use SwerveCal/Start, Capture, Complete and Save in Shuffleboard or SmartDashboard. Offline tests: javac -d out src/main/java/frc/robot/calibration/AngleMath.java src/main/java/frc/robot/calibration/CalibrationResult.java src/main/java/frc/robot/calibration/OffsetStore.java src/main/java/frc/robot/calibration/SwerveCalibrationWizard.java tools/CalibrationSelfTest.java && java -cp out CalibrationSelfTest.
```

## Project layout
- `CHANGELOG.md`
- `LICENSE`
- `README.md`
- `VERSION`
- `docs/DEVLOG.md`
- `src/main/java/frc/robot/calibration/AngleMath.java`
- `src/main/java/frc/robot/calibration/CalibrationDashboard.java`
- `src/main/java/frc/robot/calibration/CalibrationResult.java`
- `src/main/java/frc/robot/calibration/OffsetStore.java`
- `src/main/java/frc/robot/calibration/PreferencesOffsetStore.java`
- `src/main/java/frc/robot/calibration/SwerveCalibrationWizard.java`
- `tools/CalibrationSelfTest.java`

## Versioning
This repository follows a versioned commit timeline: each commit in the history records a concrete milestone, starting from 0.1.0 up to v1.0.0. See `CHANGELOG.md` for the full release timeline.

## License
MIT © 2026 Alpha Insiders
