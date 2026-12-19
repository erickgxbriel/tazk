# Spec: linux-habits-parity

## Purpose

Garante paridade das evoluções de Hábitos do Tazk Android no `tazk-linux`: seções por período do dia, duração finita de meta, metas diárias de quantidade, modo compacto e painel Overview.

## ADDED Requirements

### Requirement: Time-of-day grouping for habits
Habits SHALL support an optional time-of-day group (Anytime, Morning, Afternoon, Evening) and group habit cards into matching sections on the Habits screen.

#### Scenario: Assigning a habit to Morning
- **WHEN** the user creates or edits a habit and assigns it to the Morning section
- **THEN** the Habits view MUST render that habit under the Morning section header

### Requirement: Daily quantity targets and finite goal duration
Habits SHALL support an optional daily quantity target (with unit label and progress counter) and an optional finite goal duration in days, persisted in SQLite and JSON v2 backups.

#### Scenario: Incrementing a quantity-based habit
- **WHEN** a habit has a daily target of `8` units and the user increments its progress for today
- **THEN** the progress counter MUST update immediately, persist to SQLite, and mark the habit complete once the target is reached

### Requirement: Compact view toggle and Habits Overview panel
The Habits screen SHALL provide a compact view toggle and an Overview panel summarizing total active habits, completion rate for today, and top current streaks.

#### Scenario: Opening the Habits Overview panel
- **WHEN** the user activates the Overview action in Habits
- **THEN** a frosted glass modal MUST display aggregate habit metrics and close cleanly with `Escape`
