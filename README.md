# Swerve Offset Calibration Wizard

> Swerve modules drive crooked or backwards after a wheel swap when absolute encoder offsets are recalculated by hand and wrap at the 0/1 rotation seam. This wizard walks the pit crew through straight-ahead capture on Shuffleboard/SmartDashboard, averages samples with circular statistics, rejects noisy modules, and prints paste-ready offset constants.

**Stack:** FRC - Java (WPILib)

**Status:** v0.17.0 development checkpoint (2026-11-24)

## Recent checkpoints
- v0.12.0 (2025-11-26): Add first calibration self-test for circular statistics and happy path
- v0.13.0 (2026-09-18): Harden wizard constructor validation, phase guards and step guidance
- v0.14.0 (2026-10-13): Harden dashboard wiring with per-module previews and manual button reset
- v0.15.0 (2026-10-21): document Expand calibration tests for retries, noisy rejection and persistence implementation notes in DEVLOG
- v0.16.0 (2026-11-18): Expand calibration tests for retries, noisy rejection and persistence
- v0.17.0 (2026-11-24): polish Harden Preferences offset store keys and verify formatting and merge edge cases implementation...

## Next milestone
- v1.0.0: Harden Preferences offset store keys and verify formatting and merge edge cases
