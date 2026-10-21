# Swerve Offset Calibration Wizard

> Swerve modules drive crooked or backwards after a wheel swap when absolute encoder offsets are recalculated by hand and wrap at the 0/1 rotation seam. This wizard walks the pit crew through straight-ahead capture on Shuffleboard/SmartDashboard, averages samples with circular statistics, rejects noisy modules, and prints paste-ready offset constants.

**Stack:** FRC - Java (WPILib)

**Status:** v0.15.0 development checkpoint (2026-10-21)

## Recent checkpoints
- v0.10.0 (2025-05-02): Publish calibration steps and button handlers over SmartDashboard for Shuffleboard
- v0.11.0 (2025-08-03): Support per-module retries and saving locked offsets through the store
- v0.12.0 (2025-11-26): Add first calibration self-test for circular statistics and happy path
- v0.13.0 (2026-09-18): Harden wizard constructor validation, phase guards and step guidance
- v0.14.0 (2026-10-13): Harden dashboard wiring with per-module previews and manual button reset
- v0.15.0 (2026-10-21): document Expand calibration tests for retries, noisy rejection and persistence implementation notes in DEVLOG

## Next milestone
- v0.16.0: Expand calibration tests for retries, noisy rejection and persistence
