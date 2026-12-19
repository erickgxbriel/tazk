# Spec: linux-tasks-parity

## Purpose

Garante paridade das funcionalidades avançadas de Tarefas do Tazk Android no `tazk-linux`: Smart Lists, reordenação manual persistente, estimativa/progresso de Pomodoro, time blocking e múltiplos lembretes locais.

## ADDED Requirements

### Requirement: Persistent manual task ordering
Tasks SHALL store a manual `sort_order` value persisted in SQLite and preserved in JSON v2 backups, allowing users to move tasks up or down within their current list.

#### Scenario: Reordering two tasks manually
- **WHEN** the user moves a task up or down in the task list
- **THEN** the updated `sort_order` MUST persist in SQLite and remain identical after restarting the app

### Requirement: Smart Lists creation and evaluation
The application SHALL allow creating, editing, deleting, and selecting custom Smart Lists that filter tasks dynamically by priority, due date/overdue status, recurrence, and completion state.

#### Scenario: Filtering tasks with a saved Smart List
- **WHEN** the user creates a Smart List matching high-priority incomplete tasks and selects it
- **THEN** the task list MUST immediately display only tasks satisfying every configured rule of that Smart List

### Requirement: Pomodoro target and progress tracking per task
Tasks SHALL support an optional `estimated_pomodoros` target and a `completed_pomodoros` counter, displaying progress badges and auto-incrementing when a linked Pomodoro focus session completes.

#### Scenario: Completing a linked Pomodoro session
- **WHEN** a Pomodoro focus session linked to a task finishes normally
- **THEN** the linked task's `completed_pomodoros` count MUST increment by 1 and persist to SQLite

### Requirement: Task duration persistence for time blocking
Tasks SHALL support an optional `duration_minutes` value parsed and persisted in SQLite and included in JSON v2 backups.

#### Scenario: Saving a task with due time and duration
- **WHEN** the user enters a due time and duration (for example, `60` minutes) in the task editor and saves
- **THEN** the task MUST store `duration_minutes` and display a duration badge in task cards and Agenda timeline

### Requirement: Multiple local reminders per task
Tasks SHALL support multiple reminder offsets (in minutes before due date/time) persisted in SQLite and dispatched locally via desktop notifications (`notify-rust`) without network access.

#### Scenario: Triggering a scheduled local reminder
- **WHEN** a task with an active due time and reminder offset reaches its reminder window while the app is running
- **THEN** the app MUST emit a native Linux desktop notification once for that reminder offset
