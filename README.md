# Swerve Offset Calibration Wizard

> Swerve modules drive crooked or backwards after a wheel swap when absolute encoder offsets are recalculated by hand and wrap at the 0/1 rotation seam. This wizard walks the pit crew through straight-ahead capture on Shuffleboard/SmartDashboard, averages samples with circular statistics, rejects noisy modules, and prints paste-ready offset constants.

**Stack:** FRC - Java (WPILib)

**Status:** v0.6.0 development checkpoint (2021-05-16)

## Recent checkpoints
- v0.1.0 (2019-12-17): Add rotation normalization helpers for wrap-safe swerve angle math
- v0.2.0 (2019-12-28): prepare Implement circular mean and max-deviation spread for noisy samples implementation notes in DEVLOG
- v0.3.0 (2020-10-25): Implement circular mean and max-deviation spread for noisy samples
- v0.4.0 (2021-05-02): Add immutable calibration result with summary and constants generator
- v0.5.0 (2021-05-07): prepare Build calibration wizard state machine with capture, evaluate and complete implementation notes in...
- v0.6.0 (2021-05-16): tighten Build calibration wizard state machine with capture, evaluate and complete implementation notes in...

## Next milestone
- v0.7.0: Build calibration wizard state machine with capture, evaluate and complete
