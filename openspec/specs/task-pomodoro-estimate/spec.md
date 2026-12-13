# task-pomodoro-estimate Specification

## Purpose

TBD - created by archiving change v07-smart-lists-pomodoro-estimate. Update Purpose after archive.

## Requirements

### Requirement: Pomodoro target and progress tracking per task
O sistema SHALL permitir definir uma meta `estimatedPomodoros: Int?` por tarefa, exibir `completedPomodoros/estimatedPomodoros` no card da tarefa e incrementar `completedPomodoros` automaticamente ao concluir uma sessão `FocusMode.POMODORO` vinculada àquela tarefa.

#### Scenario: Completing linked Pomodoro increments task progress
- **WHEN** uma sessão `FocusMode.POMODORO` com `isCompleted = true` e `taskId != null` é persistida
- **THEN** o campo `completedPomodoros` da tarefa correspondente MUST ser incrementado em `1` no Room
