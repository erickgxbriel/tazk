# Spec: linux-core-views

## Purpose

Garante paridade funcional de todas as telas, fluxos e integrações locais do `tazk-linux` após a migração para GPUI, mantendo 100% de compatibilidade com os dados SQLite, o domínio existente, os idiomas PT-BR/EN/ES e o formato JSON v2 do Tazk Android.

## ADDED Requirements

### Requirement: Full feature parity across all core views
The redesigned UI SHALL preserve all existing functionality across Tasks (Inbox/Today/Completed, priorities, notes, subtasks, due date/time, recurrence, postpone overdue, quick Focus link), Calendar (week strip, daily tasks and habits), Focus (Pomodoro presets, Stopwatch, linked task, animated orb, completion alert, auto-start, native notifications), Habits (frequency rules, streaks, 7-day dots), Global Search, and Stats.

#### Scenario: Creating and editing a task with subtasks and recurrence
- **WHEN** the user opens the Task editor, sets title, notes, priority, due date/time, recurrence, and subtasks, and saves
- **THEN** the task MUST persist to SQLite and immediately appear in the matching Task and Calendar views

#### Scenario: Running and completing a focus session
- **WHEN** the user starts a Pomodoro or Stopwatch session (optionally linked to a task) and completes or stops it
- **THEN** the orb MUST update smoothly each tick, send a desktop notification when configured, and save the completed session to SQLite

### Requirement: Offline-first persistence and Android backup compatibility
The application SHALL remain 100% offline-first and preserve the existing SQLite schema and JSON v2 backup export/import format compatible with Tazk for Android.

#### Scenario: Exporting and importing a JSON v2 backup
- **WHEN** the user exports a backup or imports a valid Tazk Android JSON v2 backup from Settings
- **THEN** tasks, subtasks, habits, habit logs, and focus sessions MUST round-trip without data loss or schema incompatibility

### Requirement: Settings appearance controls and tri-lingual parity
Settings SHALL expose language selection (PT-BR, EN, ES), focus alert mode, auto-start toggles, backup actions, and Sonora-inspired appearance controls (surface blur toggle, compositor window blur toggle when supported, window opacity slider, and corner rounding), with 100% string parity across all three languages.

#### Scenario: Switching language at runtime
- **WHEN** the user selects Português (BR), English, or Español in Settings
- **THEN** all visible labels, placeholders, tooltips, and newly added appearance labels MUST update immediately across every view
