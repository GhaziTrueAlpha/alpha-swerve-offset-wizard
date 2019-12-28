# Swerve Offset Calibration Wizard

> Swerve modules drive crooked or backwards after a wheel swap when absolute encoder offsets are recalculated by hand and wrap at the 0/1 rotation seam. This wizard walks the pit crew through straight-ahead capture on Shuffleboard/SmartDashboard, averages samples with circular statistics, rejects noisy modules, and prints paste-ready offset constants.

**Stack:** FRC - Java (WPILib)

**Status:** v0.2.0 development checkpoint (2019-12-28)

## Recent checkpoints
- v0.1.0 (2019-12-17): Add rotation normalization helpers for wrap-safe swerve angle math
- v0.2.0 (2019-12-28): prepare Implement circular mean and max-deviation spread for noisy samples implementation notes in DEVLOG

## Next milestone
- v0.3.0: Implement circular mean and max-deviation spread for noisy samples
