# Spec: linux-calendar-parity

## Purpose

Garante paridade da Agenda do Tazk Android no `tazk-linux`: alternância entre modo semanal e mensal, indicadores de carga diária na grade mensal e blocos de tempo proporcionais na timeline diária.

## ADDED Requirements

### Requirement: Weekly and monthly calendar mode toggle
The Calendar view SHALL provide a toggle between Weekly strip mode and full Monthly grid mode with previous/next month navigation and a jump-to-today action.

#### Scenario: Switching from weekly view to monthly view
- **WHEN** the user selects Month mode in the Calendar view
- **THEN** the view MUST display the full calendar grid for the active month and highlight today and the selected day

### Requirement: Daily workload indicators in month grid
Each day cell in the Month grid SHALL display compact workload indicators representing scheduled tasks and habits for that date.

#### Scenario: Inspecting a busy day in the month grid
- **WHEN** a day has pending tasks or scheduled habits
- **THEN** its cell MUST show visual indicator dots/counts and selecting it MUST reveal that day's items below

### Requirement: Proportional time blocks in Agenda timeline
Tasks with both a scheduled `due_time_minutes` and a `duration_minutes` SHALL render as proportional time-block cards showing start time, end time, and duration.

#### Scenario: Viewing a timed task with duration
- **WHEN** the selected day contains a task starting at `14:00` with duration `90` minutes
- **THEN** the Agenda timeline MUST display the block labeled `14:00–15:30` scaled proportionally relative to shorter blocks
