# task-multi-reminders Specification

## Purpose

TBD - created by archiving change v06-timeblock-month-reminders. Update Purpose after archive.

## Requirements

### Requirement: Multiple reminder offsets per task
O sistema SHALL permitir configurar múltiplos lembretes antecipados por tarefa (ex.: *Na hora* `0`, *15 min antes* `15`, *1 hora antes* `60`, *1 dia antes* `1440`), armazenados em `TaskEntity.reminderOffsetsMinutes`.

#### Scenario: Task schedules multiple alarms in AlarmManager
- **WHEN** uma tarefa futura com data e horário possui múltiplos offsets selecionados (ex.: `0, 30, 1440`)
- **THEN** o `TaskReminderScheduler` SHALL agendar um alarme distinto no `AlarmManager` para cada offset futuro utilizando `requestCode` determinístico por `(taskId, offsetMinutes)`

#### Scenario: Canceling or completing task cancels all its reminders
- **WHEN** a tarefa é concluída, excluída ou tem seus lembretes desmarcados
- **THEN** todos os `PendingIntent`s agendados para os offsets daquela tarefa MUST ser cancelados no `AlarmManager`
