# habits-evolution Specification

## Purpose

TBD - created by archiving change v10-habits-goals-shortcuts-support. Update Purpose after archive.

## Requirements

### Requirement: Time-of-day sections, finite goal durations, and daily quantity targets
The system SHALL support organizing habits by `HabitSection` (`MORNING`, `AFTERNOON`, `EVENING`, `ANYTIME`), optional finite `goalDays` with `startEpochDay`, and `dailyTargetCount` with an optional `unitLabel`.

#### Scenario: Incrementing a quantity-based habit
- **WHEN** a habit has `dailyTargetCount > 1` (e.g. `3 cups`)
- **THEN** tapping its check button increments `progressCount` by `1` until `progressCount >= dailyTargetCount`, and marks the day complete only when the target is reached.

#### Scenario: Tracking finite goal progress
- **WHEN** a habit has `goalDays` set (e.g. `30`)
- **THEN** the habit card displays completed days out of `goalDays` (e.g. `12/30d`) counted from `startEpochDay`.

### Requirement: Compact view toggle and Habits Overview sheet
The Habits tab SHALL provide a persistent Compact/Detailed view toggle and an Overview sheet with Week, Month heatmap, and Record timeline tabs.

#### Scenario: Switching to Compact mode
- **WHEN** the user taps the Compact toggle on the Habits tab
- **THEN** `UserPreferences.habitsCompactMode` is persisted and each habit renders as a single-row `CompactHabitCard`.
