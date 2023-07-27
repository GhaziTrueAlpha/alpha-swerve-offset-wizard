# Swerve Offset Calibration Wizard

> Swerve modules drive crooked or backwards after a wheel swap when absolute encoder offsets are recalculated by hand and wrap at the 0/1 rotation seam. This wizard walks the pit crew through straight-ahead capture on Shuffleboard/SmartDashboard, averages samples with circular statistics, rejects noisy modules, and prints paste-ready offset constants.

**Stack:** FRC - Java (WPILib)

**Status:** v0.9.0 development checkpoint (2023-07-27)

## Recent checkpoints
- v0.4.0 (2021-05-02): Add immutable calibration result with summary and constants generator
- v0.5.0 (2021-05-07): prepare Build calibration wizard state machine with capture, evaluate and complete implementation notes in...
- v0.6.0 (2021-05-16): tighten Build calibration wizard state machine with capture, evaluate and complete implementation notes in...
- v0.7.0 (2022-08-09): Build calibration wizard state machine with capture, evaluate and complete
- v0.8.0 (2023-07-17): Add offset persistence contract and WPILib Preferences-backed store
- v0.9.0 (2023-07-27): prepare Publish calibration steps and button handlers over SmartDashboard for Shuffleboard implementation...

## Next milestone
- v0.10.0: Publish calibration steps and button handlers over SmartDashboard for Shuffleboard
